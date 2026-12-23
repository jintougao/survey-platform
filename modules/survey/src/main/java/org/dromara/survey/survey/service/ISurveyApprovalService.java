package org.dromara.survey.survey.service;

import org.dromara.survey.survey.domain.dto.ApprovalDto;
import org.dromara.survey.survey.domain.dto.ApprovalSubmitResultDto;
import org.dromara.survey.survey.domain.dto.ApprovalTaskDto;
import org.dromara.survey.survey.domain.dto.VersionApprovalBriefDto;

import java.util.List;

/**
 * 问卷审批服务（提交 / 同意 / 驳回 / 撤回 / 版本审批记录）
 */
public interface ISurveyApprovalService {

    /**
     * 提交版本审批（提交人为当前层审批人时自动通过该层）
     */
    ApprovalSubmitResultDto submit(Long versionId, String submitNote);

    /**
     * 审批通过当前任务
     */
    void approve(Long taskId, String comment);

    /**
     * 审批驳回当前任务
     */
    void reject(Long taskId, String comment);

    /**
     * 撤回审批单
     */
    void withdraw(Long approvalId);

    /**
     * 查询版本的全部审批记录
     */
    List<ApprovalDto> listByVersion(Long versionId);

    /**
     * 查询当前用户的待办审批任务
     */
    List<ApprovalTaskDto> myPendingTasks();

    /**
     * 查询问卷各版本最近一次审批的审批人与审批时间
     */
    List<VersionApprovalBriefDto> listLatestApprovalBriefs(Long surveyId);
}
