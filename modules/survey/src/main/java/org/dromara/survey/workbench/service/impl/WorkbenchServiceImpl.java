package org.dromara.survey.workbench.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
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
        long totalSurveys = count(surveyInfoMapper.selectCount(Wrappers.<SurveyInfo>lambdaQuery()
            .ne(SurveyInfo::getStatus, 9)));
        long collecting = count(surveyInfoMapper.selectCount(Wrappers.<SurveyInfo>lambdaQuery()
            .eq(SurveyInfo::getStatus, 2)));
        long draft = count(surveyInfoMapper.selectCount(Wrappers.<SurveyInfo>lambdaQuery()
            .eq(SurveyInfo::getStatus, 0)));
        result.put("surveyTotal", totalSurveys);
        result.put("surveyCollecting", collecting);
        result.put("surveyDraft", draft);
        result.put("deliveryActive", count(deliveryMapper.selectCount(Wrappers.<SurveyDelivery>lambdaQuery()
            .eq(SurveyDelivery::getStatus, 2))));
        result.put("ticketPending", count(ticketMapper.selectCount(Wrappers.<SurveyTicket>lambdaQuery()
            .in(SurveyTicket::getStatus, List.of(0, 1, 2, 3)))));
        result.put("approvalPending", (long) approvalService.myPendingTasks().size());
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
            QueryWrapper<SurveyDelivery> dw = new QueryWrapper<>();
            dw.eq("survey_id", survey.getId());
            for (SurveyDelivery d : deliveryMapper.selectList(dw)) {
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
        for (SurveyTicket ticket : ticketMapper.selectList(Wrappers.<SurveyTicket>lambdaQuery()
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
