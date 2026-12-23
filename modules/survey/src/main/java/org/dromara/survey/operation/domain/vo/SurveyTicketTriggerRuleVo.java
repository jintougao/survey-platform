package org.dromara.survey.operation.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.operation.domain.dto.SurveyTicketTriggerRuleDto;

/**
 * SurveyTicketTriggerRule VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyTicketTriggerRuleDto.class)
public class SurveyTicketTriggerRuleVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 主键ID
     */
    private Long id;
    /**
     * 规则编码（R01 差评答卷 / R02 AI 文本 / R03 旅程节点 / R04 报告结论 / R06 系统通知...，唯一）
     */
    private String ruleCode;
    /**
     * 规则名称
     */
    private String ruleName;
    /**
     * 触发源（对应 source_type：2/3/4/5/7）
     */
    private Integer triggerSource;
    /**
     * 阈值与条件配置：如 {questionIds:[], lowScore:2, promptScore:3, negativeRatio:0.3, minSamples:30, nodeScore:60, journeyId:null}
     */
    private String conditionJson;
    /**
     * 1 自动建单 2 仅提示 3 关闭（默认 R01-R03 为 2，R04 仅人工）
     */
    private Integer actionMode;
    /**
     * 1 整改工单 2 通知工单
     */
    private Integer ticketType;
    /**
     * 1 一般 2 紧急
     */
    private Integer priority;
    /**
     * 默认整改期限天数
     */
    private Integer dueDays;
    /**
     * 1 来源科室 2 问卷归属科室 3 指定科室（resp_dept_id）；缺省按 1->2 回退
     */
    private Integer respDeptStrategy;
    /**
     * 指定责任科室（可空）
     */
    private Long respDeptId;
    /**
     * 1 启用 0 停用
     */
    private Integer enabled;
}
