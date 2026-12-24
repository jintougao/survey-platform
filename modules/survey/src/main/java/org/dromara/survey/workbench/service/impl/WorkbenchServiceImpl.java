package org.dromara.survey.workbench.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.survey.analysis.service.ISurveyAnalysisService;
import org.dromara.survey.analysis.domain.dto.MultiDimQueryDto;
import org.dromara.survey.collect.domain.SurveyDelivery;
import org.dromara.survey.collect.mapper.SurveyDeliveryMapper;
import org.dromara.survey.operation.domain.SurveyTicket;
import org.dromara.survey.operation.mapper.SurveyTicketMapper;
import org.dromara.survey.survey.domain.SurveyInfo;
import org.dromara.survey.survey.mapper.SurveyInfoMapper;
import org.dromara.survey.survey.service.ISurveyApprovalService;
import org.dromara.survey.survey.domain.dto.ApprovalTaskDto;
import org.dromara.survey.workbench.service.IWorkbenchService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 工作台服务实现
 */
@Service
@RequiredArgsConstructor
public class WorkbenchServiceImpl implements IWorkbenchService {

    private final SurveyInfoMapper surveyInfoMapper;
    private final SurveyDeliveryMapper deliveryMapper;
    private final SurveyTicketMapper ticketMapper;
    private final ISurveyApprovalService approvalService;
    private final ISurveyAnalysisService analysisService;

    /**
     * 查询工作台概览统计
     */
    @Override
    public Map<String, Object> overview() {
        Map<String, Object> result = new LinkedHashMap<>();
        // 问卷总数排除已删除（状态9）
        long totalSurveys = count(surveyInfoMapper.selectCount(Wrappers.<SurveyInfo>lambdaQuery()
            .ne(SurveyInfo::getStatus, 9)));
        // 进行中（状态2）与草稿（状态0）问卷数
        long collecting = count(surveyInfoMapper.selectCount(Wrappers.<SurveyInfo>lambdaQuery()
            .eq(SurveyInfo::getStatus, 2)));
        long draft = count(surveyInfoMapper.selectCount(Wrappers.<SurveyInfo>lambdaQuery()
            .eq(SurveyInfo::getStatus, 0)));
        result.put("surveyTotal", totalSurveys);
        result.put("surveyCollecting", collecting);
        result.put("surveyDraft", draft);
        // 生效中投放任务数（状态2）
        result.put("deliveryActive", count(deliveryMapper.selectCount(Wrappers.<SurveyDelivery>lambdaQuery()
            .eq(SurveyDelivery::getStatus, 2))));
        // 待处理工单数（状态0~3，按工单数据权限过滤）
        result.put("ticketPending", count(ticketMapper.selectCountDataScope(Wrappers.<SurveyTicket>lambdaQuery()
            .in(SurveyTicket::getStatus, List.of(0, 1, 2, 3)))));
        // 当前登录人待审批待办数
        result.put("approvalPending", (long) approvalService.myPendingTasks().size());
        // 全量满意度趋势
        MultiDimQueryDto query = new MultiDimQueryDto();
        result.put("trend", analysisService.trend(query));
        result.put("generatedAt", new Date());
        return result;
    }

    /**
     * 查询最近更新的问卷（含回收进度）
     */
    @Override
    public List<Map<String, Object>> recentSurveys() {
        // 排除已删除问卷，按更新时间倒序取前10条
        List<SurveyInfo> surveys = surveyInfoMapper.selectList(Wrappers.<SurveyInfo>lambdaQuery()
            .ne(SurveyInfo::getStatus, 9)
            .orderByDesc(SurveyInfo::getUpdateTime)
            .last("limit 10"));
        List<Map<String, Object>> result = new ArrayList<>();
        for (SurveyInfo survey : surveys) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("surveyId", survey.getId());
            row.put("title", survey.getTitle());
            row.put("status", survey.getStatus());
            row.put("activeVersionId", survey.getActiveVersionId());
            row.put("updateTime", survey.getUpdateTime());
            Long target = 0L;
            // 样本目标量 = 该问卷各投放批次目标量之和
            for (SurveyDelivery d : deliveryMapper.selectList(Wrappers.<SurveyDelivery>lambdaQuery()
                .eq(SurveyDelivery::getSurveyId, survey.getId()))) {
                if (d.getSampleTarget() != null) {
                    target += d.getSampleTarget();
                }
            }
            row.put("target", target);
            result.add(row);
        }
        return result;
    }

    /**
     * 查询当前用户待办汇总
     */
    @Override
    public Map<String, Object> todos() {
        Map<String, Object> result = new LinkedHashMap<>();
        List<Map<String, Object>> tickets = new ArrayList<>();
        // 待处理工单（状态0~3，按工单数据权限过滤）按ID倒序取最近20条
        for (SurveyTicket ticket : ticketMapper.selectListDataScope(Wrappers.<SurveyTicket>lambdaQuery()
            .in(SurveyTicket::getStatus, List.of(0, 1, 2, 3))
            .orderByDesc(SurveyTicket::getId)
            .last("limit 20"))) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("ticketId", ticket.getId());
            row.put("ticketNo", ticket.getTicketNo());
            row.put("title", ticket.getTitle());
            row.put("status", ticket.getStatus());
            row.put("dueDate", ticket.getDueDate());
            tickets.add(row);
        }
        result.put("tickets", tickets);
        // [主流程闭环] 仅展示当前登录人可处理的审批待办（指定人/角色池 + 机构范围过滤）
        List<Map<String, Object>> approvalTasks = new ArrayList<>();
        // 审批待办最多返回20条
        for (ApprovalTaskDto task : approvalService.myPendingTasks()) {
            if (approvalTasks.size() >= 20) {
                break;
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("taskId", task.getId());
            row.put("approvalId", task.getApprovalId());
            row.put("levelNo", task.getLevelNo());
            row.put("requiredRoleKey", task.getRequiredRoleKey());
            row.put("createTime", task.getCreateTime());
            approvalTasks.add(row);
        }
        result.put("approvalTasks", approvalTasks);
        return result;
    }

    /**
     * 统计计数空值归一化为 0
     */
    private long count(Long value) {
        return value == null ? 0L : value;
    }
}
