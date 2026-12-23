package org.dromara.survey.survey.controller.web;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.idempotent.annotation.RepeatSubmit;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.web.core.BaseController;
import org.dromara.survey.survey.domain.vo.ApprovalActionVo;
import org.dromara.survey.survey.domain.vo.ApprovalSubmitResultVo;
import org.dromara.survey.survey.domain.vo.ApprovalSubmitVo;
import org.dromara.survey.survey.domain.vo.ApprovalTaskVo;
import org.dromara.survey.survey.domain.vo.ApprovalVo;
import org.dromara.survey.survey.converter.ApprovalConverter;
import org.dromara.survey.survey.service.ISurveyApprovalService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

/**
 * 问卷审批管理
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/web/survey/approval")
public class SurveyApprovalController extends BaseController {

    private final ISurveyApprovalService approvalService;

    /**
     * 提交问卷版本审批
     */
    @SaCheckPermission("survey:manage:edit")
    @Log(title = "问卷审批", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/version/{versionId}/submit-approval")
    public R<ApprovalSubmitResultVo> submit(@NotNull(message = "版本ID不能为空") @PathVariable Long versionId,
                                            @Validated @RequestBody(required = false) ApprovalSubmitVo reqVo) {
        String note = reqVo == null ? null : reqVo.getSubmitNote();
        return R.ok(ApprovalConverter.toResultVo(approvalService.submit(versionId, note)));
    }

    /**
     * 审批通过当前审批任务
     */
    @SaCheckPermission("survey:approval:approve")
    @Log(title = "问卷审批", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/task/{taskId}/approve")
    public R<Void> approve(@NotNull(message = "任务ID不能为空") @PathVariable Long taskId,
                           @Validated @RequestBody(required = false) ApprovalActionVo reqVo) {
        approvalService.approve(taskId, reqVo == null ? null : reqVo.getComment());
        return R.ok();
    }

    /**
     * 审批驳回当前审批任务
     */
    @SaCheckPermission("survey:approval:reject")
    @Log(title = "问卷审批", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/task/{taskId}/reject")
    public R<Void> reject(@NotNull(message = "任务ID不能为空") @PathVariable Long taskId,
                          @Validated @RequestBody(required = false) ApprovalActionVo reqVo) {
        approvalService.reject(taskId, reqVo == null ? null : reqVo.getComment());
        return R.ok();
    }

    /**
     * 撤回审批单
     */
    @SaCheckPermission("survey:manage:edit")
    @Log(title = "问卷审批", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/instance/{approvalId}/withdraw")
    public R<Void> withdraw(@NotNull(message = "审批ID不能为空") @PathVariable Long approvalId) {
        approvalService.withdraw(approvalId);
        return R.ok();
    }

    /**
     * 查询指定版本的全部审批记录
     */
    @SaCheckPermission("survey:approval:list")
    @GetMapping("/version/{versionId}")
    public R<List<ApprovalVo>> listByVersion(@NotNull(message = "版本ID不能为空") @PathVariable Long versionId) {
        return R.ok(ApprovalConverter.toVoList(approvalService.listByVersion(versionId)));
    }

    /**
     * 查询当前用户的待办审批任务
     */
    @SaCheckPermission("survey:approval:list")
    @GetMapping("/task/my")
    public R<List<ApprovalTaskVo>> myPendingTasks() {
        List<ApprovalTaskVo> list = new ArrayList<>();
        approvalService.myPendingTasks().forEach(t -> list.add(ApprovalConverter.toTaskVo(t)));
        return R.ok(list);
    }
}
