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
import org.dromara.survey.collect.domain.vo.SurveyContactFieldVo;
import org.dromara.survey.collect.service.ISurveyContactFieldService;
import org.dromara.survey.collect.domain.dto.SurveyContactFieldDto;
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
 * 联系人自定义字段
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/web/object/contact-field")
public class SurveyContactFieldController extends BaseController {

    private final ISurveyContactFieldService surveyContactFieldService;

    /**
     * 分页
     */
    @SaCheckPermission("survey:object:field:list")
    @GetMapping("/page")
    public TableDataInfo<SurveyContactFieldVo> page(SurveyContactFieldVo reqVo, PageQuery pageQuery) {
        Page<SurveyContactFieldDto> page = surveyContactFieldService.page(VoConverter.toDto(reqVo, SurveyContactFieldDto.class), pageQuery);
        return TableDataInfo.build(page.convert(dto -> VoConverter.toVo(dto, SurveyContactFieldVo.class)));
    }

    /**
     * 详情
     */
    @SaCheckPermission("survey:object:field:list")
    @GetMapping("/{id}")
    public R<SurveyContactFieldVo> getInfo(@PathVariable Long id) {
        return R.ok(VoConverter.toVo(surveyContactFieldService.get(id), SurveyContactFieldVo.class));
    }
    /**
     * 新增
     */
    @SaCheckPermission("survey:object:field:edit")
    @Log(title = "联系人自定义字段", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<Long> add(@Validated @RequestBody SurveyContactFieldVo reqVo) {
        return R.ok(surveyContactFieldService.save(VoConverter.toDto(reqVo, SurveyContactFieldDto.class)));
    }

    /**
     * 修改
     */
    @SaCheckPermission("survey:object:field:edit")
    @Log(title = "联系人自定义字段", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping
    public R<Void> edit(@Validated @RequestBody SurveyContactFieldVo reqVo) {
        surveyContactFieldService.update(VoConverter.toDto(reqVo, SurveyContactFieldDto.class));
        return R.ok();
    }

    /**
     * 删除
     */
    @SaCheckPermission("survey:object:field:edit")
    @Log(title = "联系人自定义字段", businessType = BusinessType.DELETE)
    @RepeatSubmit()
    @DeleteMapping("/{ids}")
    public R<Void> remove(@PathVariable List<Long> ids) {
        surveyContactFieldService.remove(ids);
        return R.ok();
    }
}
