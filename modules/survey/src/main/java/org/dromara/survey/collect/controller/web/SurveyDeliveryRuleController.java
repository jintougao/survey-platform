package org.dromara.survey.collect.controller.web;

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
import org.dromara.survey.collect.domain.vo.SurveyDeliveryRuleVo;
import org.dromara.survey.collect.service.ISurveyDeliveryRuleService;
import org.dromara.survey.collect.domain.dto.SurveyDeliveryRuleDto;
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
 * 投放触发规则
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/web/survey/delivery/rule")
public class SurveyDeliveryRuleController extends BaseController {

    private final ISurveyDeliveryRuleService surveyDeliveryRuleService;

    /**
     * 分页
     */
    @SaCheckPermission("survey:delivery:list")
    @GetMapping("/page")
    public TableDataInfo<SurveyDeliveryRuleVo> page(SurveyDeliveryRuleVo reqVo, PageQuery pageQuery) {
        Page<SurveyDeliveryRuleDto> page = surveyDeliveryRuleService.page(VoConverter.toDto(reqVo, SurveyDeliveryRuleDto.class), pageQuery);
        return TableDataInfo.build(page.convert(dto -> VoConverter.toVo(dto, SurveyDeliveryRuleVo.class)));
    }

    /**
     * 详情
     */
    @SaCheckPermission("survey:delivery:list")
    @GetMapping("/{id}")
    public R<SurveyDeliveryRuleVo> getInfo(@PathVariable Long id) {
        return R.ok(VoConverter.toVo(surveyDeliveryRuleService.get(id), SurveyDeliveryRuleVo.class));
    }
    /**
     * 新增
     */
    @SaCheckPermission("survey:delivery:add")
    @Log(title = "投放触发规则", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<Long> add(@Validated @RequestBody SurveyDeliveryRuleVo reqVo) {
        return R.ok(surveyDeliveryRuleService.save(VoConverter.toDto(reqVo, SurveyDeliveryRuleDto.class)));
    }

    /**
     * 修改
     */
    @SaCheckPermission("survey:delivery:add")
    @Log(title = "投放触发规则", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping
    public R<Void> edit(@Validated @RequestBody SurveyDeliveryRuleVo reqVo) {
        surveyDeliveryRuleService.update(VoConverter.toDto(reqVo, SurveyDeliveryRuleDto.class));
        return R.ok();
    }

    /**
     * 删除
     */
    @SaCheckPermission("survey:delivery:remove")
    @Log(title = "投放触发规则", businessType = BusinessType.DELETE)
    @RepeatSubmit()
    @DeleteMapping("/{ids}")
    public R<Void> remove(@PathVariable List<Long> ids) {
        surveyDeliveryRuleService.remove(ids);
        return R.ok();
    }
}
