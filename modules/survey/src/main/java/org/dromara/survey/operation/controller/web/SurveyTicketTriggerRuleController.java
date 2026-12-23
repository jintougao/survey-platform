package org.dromara.survey.operation.controller.web;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.survey.support.crud.VoConverter;
import org.dromara.survey.operation.domain.vo.SurveyTicketTriggerRuleVo;
import org.dromara.survey.operation.service.ISurveyTicketTriggerRuleService;
import org.dromara.survey.operation.domain.dto.SurveyTicketTriggerRuleDto;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import org.dromara.common.idempotent.annotation.RepeatSubmit;
import java.util.List;

/**
 * 建单触发规则
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/web/ticket/trigger-rule")
public class SurveyTicketTriggerRuleController extends BaseController {

    private final ISurveyTicketTriggerRuleService surveyTicketTriggerRuleService;

    /**
     * 分页
     */
    @SaCheckPermission("survey:ticket:list")
    @GetMapping("/page")
    public TableDataInfo<SurveyTicketTriggerRuleVo> page(SurveyTicketTriggerRuleVo reqVo, PageQuery pageQuery) {
        Page<SurveyTicketTriggerRuleDto> page = surveyTicketTriggerRuleService.page(VoConverter.toDto(reqVo, SurveyTicketTriggerRuleDto.class), pageQuery);
        return TableDataInfo.build(page.convert(dto -> VoConverter.toVo(dto, SurveyTicketTriggerRuleVo.class)));
    }

    /**
     * 详情
     */
    @SaCheckPermission("survey:ticket:list")
    @GetMapping("/{id}")
    public R<SurveyTicketTriggerRuleVo> getInfo(@PathVariable Long id) {
        return R.ok(VoConverter.toVo(surveyTicketTriggerRuleService.get(id), SurveyTicketTriggerRuleVo.class));
    }
    /**
     * 新增
     */
    @SaCheckPermission("survey:ticket:rule")
    @Log(title = "建单触发规则", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<Long> add(@Validated @RequestBody SurveyTicketTriggerRuleVo reqVo) {
        return R.ok(surveyTicketTriggerRuleService.save(VoConverter.toDto(reqVo, SurveyTicketTriggerRuleDto.class)));
    }

    /**
     * 修改
     */
    @SaCheckPermission("survey:ticket:rule")
    @Log(title = "建单触发规则", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping
    public R<Void> edit(@Validated @RequestBody SurveyTicketTriggerRuleVo reqVo) {
        surveyTicketTriggerRuleService.update(VoConverter.toDto(reqVo, SurveyTicketTriggerRuleDto.class));
        return R.ok();
    }

    /**
     * 删除
     */
    @SaCheckPermission("survey:ticket:rule")
    @Log(title = "建单触发规则", businessType = BusinessType.DELETE)
    @RepeatSubmit()
    @DeleteMapping("/{ids}")
    public R<Void> remove(@PathVariable List<Long> ids) {
        surveyTicketTriggerRuleService.remove(ids);
        return R.ok();
    }
}
