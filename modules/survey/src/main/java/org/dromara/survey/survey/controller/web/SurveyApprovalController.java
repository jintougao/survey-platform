package org.dromara.survey.survey.controller.web;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.idempotent.annotation.RepeatSubmit;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.survey.survey.domain.dto.ApprovalTaskRecordDto;
import org.dromara.survey.survey.domain.vo.ApprovalActionVo;
import org.dromara.survey.survey.domain.vo.ApprovalStatQueryVo;
import org.dromara.survey.survey.domain.vo.ApprovalStatVo;
import org.dromara.survey.survey.domain.vo.ApprovalTaskQueryVo;
import org.dromara.survey.survey.domain.vo.ApprovalTaskRecordVo;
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

    //提交问卷版本审批
    /*@SaCheckPermission("survey:manage:edit")
    @Log(title = "问卷审批", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/version/{versionId}/submit-approval")
    public R<ApprovalSubmitResultVo> submit(@NotNull(message = "版本ID不能为空") @PathVariable Long versionId,
                                            @Validated @RequestBody(required = false) ApprovalSubmitVo reqVo) {
        String note = reqVo == null ? null : reqVo.getSubmitNote();
        return R.ok(ApprovalConverter.toResultVo(approvalService.submit(versionId, note)));
    }*/

    /**
     * 审批通过当前审批任务
     * <p>同层全部通过后进入下一审批节点（提交人命中下一节点审批人时自动通过），末级通过则流程结束、版本生效；
     * 流转至下一节点时同步推送待办与通知。</p>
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
     * 查询指定版本的全部审批链路记录（版本ID 为 survey_version.id）
     * <p>包含该版本所有提审轮次（按 submitSeq 升序），每轮含分层审批任务节点（按 levelNo、id 排序）；
     * 驳回后重新提交沿用同一版本，返回全部历史轮次与节点记录（含已失效任务）。</p>
     */
    @SaCheckPermission("survey:approval:list")
    @GetMapping("/version/{versionId}")
    public R<List<ApprovalVo>> listByVersion(@NotNull(message = "版本ID不能为空") @PathVariable Long versionId) {
        return R.ok(ApprovalConverter.toVoList(approvalService.listByVersion(versionId)));
    }

    /**
     * 审批数据统计：待我处理数 / 我已处理数 / 全部审批中数 / 全部审批通过数
     * <p>支持查询参数 createTimeStart / createTimeEnd 按创建时间过滤（任务按 survey_approval_task.create_time，审批实例按 survey_approval.create_time）。</p>
     */
    @SaCheckPermission("survey:approval:list")
    @GetMapping("/statistics")
    public R<ApprovalStatVo> statistics(@Validated ApprovalStatQueryVo query) {
        return R.ok(ApprovalConverter.toStatVo(approvalService.statistics(ApprovalConverter.toStatQueryDto(query))));
    }

    /**
     * 审批待办 / 已办 / 所有审批记录分页查询
     * <ul>
     *     <li>scope：to do 待办（默认）/ done 已办 / all 所有审批记录</li>
     *     <li>keyword：问卷名称 / 审批号 / 提交人 任一模糊匹配</li>
     *     <li>deptId / deptName：提交人所属部门；submitterId / submitterName：提交人</li>
     *     <li>submitTimeStart / submitTimeEnd：审批提交时间范围；actTimeStart / actTimeEnd：任务处理时间范围（待办/已办生效）</li>
     *     <li>status：审批状态 0审批中 1已通过 2已驳回 3已撤销</li>
     * </ul>
     */
    @SaCheckPermission("survey:approval:list")
    @GetMapping({"/task/page"})
    public TableDataInfo<ApprovalTaskRecordVo> taskPage(@Validated ApprovalTaskQueryVo query, PageQuery pageQuery) {
        Page<ApprovalTaskRecordDto> page = approvalService.taskPage(ApprovalConverter.toTaskQueryDto(query), pageQuery);
        return TableDataInfo.build(page.convert(ApprovalConverter::toTaskRecordVo));
    }
}
