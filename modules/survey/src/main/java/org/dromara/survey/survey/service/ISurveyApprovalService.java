package org.dromara.survey.survey.service;

import org.dromara.survey.survey.service.dto.ApprovalDto;
import org.dromara.survey.survey.service.dto.ApprovalSubmitResultDto;
import org.dromara.survey.survey.service.dto.ApprovalTaskDto;

import java.util.List;

/**
 * 问卷审批服务（提交 / 同意 / 驳回 / 撤回 / 版本审批记录）
 */
public interface ISurveyApprovalService {

    ApprovalSubmitResultDto submit(Long versionId, String submitNote);

    void approve(Long taskId, String comment);

    void reject(Long taskId, String comment);

    void withdraw(Long approvalId);

    List<ApprovalDto> listByVersion(Long versionId);

    List<ApprovalTaskDto> myPendingTasks();
}
