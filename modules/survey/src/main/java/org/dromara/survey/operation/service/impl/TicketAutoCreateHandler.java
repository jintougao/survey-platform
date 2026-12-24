package org.dromara.survey.operation.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.dromara.survey.collect.domain.SurveyAnswer;
import org.dromara.survey.collect.event.AnswerSubmittedEvent;
import org.dromara.survey.collect.mapper.SurveyAnswerMapper;
import org.dromara.survey.operation.domain.SurveyTicketTriggerRule;
import org.dromara.survey.operation.mapper.SurveyTicketTriggerRuleMapper;
import org.dromara.survey.operation.service.ISurveyTicketService;
import org.dromara.survey.operation.domain.dto.TicketCreateDto;
import org.dromara.survey.survey.domain.SurveyInfo;
import org.dromara.survey.survey.mapper.SurveyInfoMapper;
import org.dromara.survey.support.utils.JsonSupport;
import org.dromara.system.domain.vo.SysDeptVo;
import org.dromara.system.service.ISysDeptService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 差评答卷自动建单处理器（《满意度问卷系统设计》§3.0.4 A R01）
 * <p>答卷提交事务提交后，仅当答卷有效且 R01 规则配置为「自动建单」（action_mode=1）时，
 * 按规则阈值、责任科室策略、期限与优先级自动创建整改工单；action_mode=2 仅提示由候选列表承载。
 * 建单失败只记录告警，不影响答卷提交主链路。</p>
 */
@Component
@RequiredArgsConstructor
public class TicketAutoCreateHandler {

    private static final Logger log = LoggerFactory.getLogger(TicketAutoCreateHandler.class);

    /** R01 规则编码：差评答卷（source_type=4） */
    private static final String RULE_R01 = "R01";
    /** 0–100 制默认低分阈值（设计默认：0–100 满意度 ≤ 60） */
    private static final int DEFAULT_LOW_SCORE_100 = 60;

    private final SurveyTicketTriggerRuleMapper ruleMapper;
    private final SurveyAnswerMapper answerMapper;
    private final SurveyInfoMapper surveyInfoMapper;
    private final ISurveyTicketService ticketService;
    private final ISysDeptService deptService;

    /**
     * 答卷提交后事件处理：按 R01 差评规则自动创建整改工单
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onAnswerSubmitted(AnswerSubmittedEvent event) {
        // 仅处理有效的答卷提交事件
        if (event == null || event.answerId() == null || !Integer.valueOf(1).equals(event.validFlag())) {
            return;
        }
        try {
            // 查询启用中的 R01 规则
            SurveyTicketTriggerRule rule = ruleMapper.selectOne(Wrappers.<SurveyTicketTriggerRule>lambdaQuery()
                .eq(SurveyTicketTriggerRule::getRuleCode, RULE_R01)
                .eq(SurveyTicketTriggerRule::getEnabled, 1)
                .last("limit 1"));
            // 仅自动建单模式触发；仅提示/关闭模式不自动建单（候选列表另行展示）
            if (rule == null || !Integer.valueOf(1).equals(rule.getActionMode())) {
                return;
            }
            // 复核答卷仍为有效状态（valid_flag=1 ∧ status=1 ∧ enable=0），并判断满意度是否命中低分阈值
            SurveyAnswer answer = answerMapper.selectById(event.answerId());
            if (answer == null || !Integer.valueOf(0).equals(answer.getEnable())
                || !Integer.valueOf(1).equals(answer.getStatus())
                || !Integer.valueOf(1).equals(answer.getValidFlag())) {
                return;
            }
            BigDecimal score = answer.getSatisfactionScore();
            if (score == null || !meetsLowScore(score, rule.getConditionJson())) {
                return;
            }
            // 按规则的责任科室策略解析归属科室
            SurveyInfo survey = surveyInfoMapper.selectById(answer.getSurveyId());
            DeptRef dept = resolveDept(rule, answer, survey);
            // 责任科室无法归属时仅提示，不自动建单（§3.0.4 B）
            if (dept == null || dept.id() == null) {
                return;
            }
            // 组装自动建单参数：来源固定为差评答卷（sourceType=4），期限按规则 dueDays 推算
            TicketCreateDto dto = new TicketCreateDto();
            dto.setTitle("差评答卷整改-答卷#" + answer.getId());
            dto.setTicketType(rule.getTicketType());
            dto.setPriority(rule.getPriority());
            if (rule.getDueDays() != null && rule.getDueDays() > 0) {
                dto.setDueDate(new Date(System.currentTimeMillis() + rule.getDueDays() * 86_400_000L));
            }
            dto.setSourceType(4);
            dto.setSourceRefId(answer.getId());
            dto.setSourceDesc("答卷#" + answer.getId() + " 满意度 " + score);
            dto.setRequirement("针对差评答卷#" + answer.getId() + "（满意度 " + score + "）进行原因分析并落实整改");
            dto.setRuleCode(RULE_R01);
            dto.setRespDeptId(dept.id());
            dto.setRespDeptName(dept.name());
            // 调用工单服务建单（内部按 ruleCode:sourceType:sourceRefId 去重键幂等）
            ticketService.create(dto);
        } catch (Exception e) {
            log.warn("R01 差评答卷自动建单失败 answerId={}: {}", event.answerId(), e.getMessage());
        }
    }

    /**
     * 判断满意度是否达到低分阈值：答卷 satisfactionScore 统一为 0–100 刻度；
     * 规则 condition.lowScore100 直接作为 0–100 阈值；condition.lowScore 为 5 分制阈值，按比例换算（×20）；
     * 两者皆无时取默认 60。
     */
    private boolean meetsLowScore(BigDecimal score, String conditionJson) {
        if (score == null) {
            return false;
        }
        JsonNode condition;
        try {
            condition = JsonSupport.parse(conditionJson);
        } catch (Exception e) {
            condition = null;
        }
        // 阈值优先级：lowScore100（0–100 制）> lowScore（5 分制×20 换算）> 默认 60
        double threshold100;
        if (condition != null && condition.hasNonNull("lowScore100")) {
            threshold100 = condition.get("lowScore100").asDouble();
        } else if (condition != null && condition.hasNonNull("lowScore")) {
            threshold100 = condition.get("lowScore").asDouble() * 20d;
        } else {
            threshold100 = DEFAULT_LOW_SCORE_100;
        }
        // 满意度不超过阈值即判定为低分
        return score.doubleValue() <= threshold100;
    }

    /**
     * 责任科室归属策略（resp_dept_strategy）：1 来源科室 → 2 问卷归属科室 → 3 指定科室；缺省按 1→2 回退。
     */
    private DeptRef resolveDept(SurveyTicketTriggerRule rule, SurveyAnswer answer, SurveyInfo survey) {
        // 来源科室优先取就诊科室，缺省取答卷归属科室
        Long sourceDeptId = answer.getVisitDeptId() != null ? answer.getVisitDeptId() : answer.getDeptId();
        String sourceDeptName = answer.getVisitDeptName() != null ? answer.getVisitDeptName() : answer.getDeptName();
        Long surveyDeptId = survey == null ? null : survey.getDeptId();
        String surveyDeptName = survey == null ? null : survey.getDeptName();
        Integer strategy = rule.getRespDeptStrategy() == null ? 1 : rule.getRespDeptStrategy();
        // 策略 3：指定科室；查不到科室名称时名称留空
        if (strategy == 3 && rule.getRespDeptId() != null) {
            Long fixedId = rule.getRespDeptId();
            String fixedName = null;
            SysDeptVo dept = deptService.selectDeptById(fixedId);
            if (dept != null) {
                fixedName = dept.getDeptName();
            }
            return new DeptRef(fixedId, fixedName);
        }
        // 策略 2：问卷归属科室优先，缺省回退来源科室
        if (strategy == 2) {
            if (surveyDeptId != null) {
                return new DeptRef(surveyDeptId, surveyDeptName);
            }
            if (sourceDeptId != null) {
                return new DeptRef(sourceDeptId, sourceDeptName);
            }
        } else {
            // 策略 1（缺省）：来源科室优先，缺省回退问卷归属科室
            if (sourceDeptId != null) {
                return new DeptRef(sourceDeptId, sourceDeptName);
            }
            if (surveyDeptId != null) {
                return new DeptRef(surveyDeptId, surveyDeptName);
            }
        }
        return null;
    }

    private record DeptRef(Long id, String name) {
    }
}
