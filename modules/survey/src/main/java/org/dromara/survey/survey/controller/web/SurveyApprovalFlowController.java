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
import org.dromara.survey.survey.domain.vo.ApprovalFlowVo;
import org.dromara.survey.survey.converter.ApprovalConverter;
import org.dromara.survey.survey.service.ISurveyApprovalFlowService;
import org.dromara.survey.survey.domain.dto.ApprovalFlowDto;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 审批流程设置（按科室两级审批）
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/web/survey/flow")
public class SurveyApprovalFlowController extends BaseController {

    private final ISurveyApprovalFlowService flowService;

    /**
     * 分页查询审批流程设置
     */
    @SaCheckPermission("survey:flow:list")
    @GetMapping("/page")
    public TableDataInfo<ApprovalFlowVo> page(ApprovalFlowVo query, PageQuery pageQuery) {
        Page<ApprovalFlowDto> page = flowService.page(ApprovalConverter.toFlowDto(query), pageQuery);
        return TableDataInfo.build(page.convert(ApprovalConverter::toFlowVo));
    }

    /**
     * 新建审批流程设置
     */
    @SaCheckPermission("survey:flow:add")
    @Log(title = "审批流程设置", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<Void> add(@Validated @RequestBody ApprovalFlowVo reqVo) {
        flowService.create(ApprovalConverter.toFlowDto(reqVo));
        return R.ok();
    }

    /**
     * 修改审批流程设置
     */
    @SaCheckPermission("survey:flow:edit")
    @Log(title = "审批流程设置", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping
    public R<Void> edit(@Validated @RequestBody ApprovalFlowVo reqVo) {
        flowService.update(ApprovalConverter.toFlowDto(reqVo));
        return R.ok();
    }

    /**
     * 删除审批流程设置
     */
    @SaCheckPermission("survey:flow:remove")
    @Log(title = "审批流程设置", businessType = BusinessType.DELETE)
    @RepeatSubmit()
    @DeleteMapping("/{ids}")
    public R<Void> remove(@NotNull(message = "流程ID不能为空") @PathVariable("ids") List<Long> ids) {
        flowService.delete(ids);
        return R.ok();
    }
}
