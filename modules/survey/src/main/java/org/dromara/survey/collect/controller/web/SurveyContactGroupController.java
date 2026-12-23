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
import org.dromara.survey.collect.domain.vo.SurveyContactGroupVo;
import org.dromara.survey.collect.service.ISurveyContactGroupService;
import org.dromara.survey.collect.domain.dto.SurveyContactGroupDto;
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
 * 联系人组
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/web/object/contact-group")
public class SurveyContactGroupController extends BaseController {

    private final ISurveyContactGroupService surveyContactGroupService;

    /**
     * 分页
     */
    @SaCheckPermission("survey:object:group:list")
    @GetMapping("/page")
    public TableDataInfo<SurveyContactGroupVo> page(SurveyContactGroupVo reqVo, PageQuery pageQuery) {
        Page<SurveyContactGroupDto> page = surveyContactGroupService.page(VoConverter.toDto(reqVo, SurveyContactGroupDto.class), pageQuery);
        return TableDataInfo.build(page.convert(dto -> VoConverter.toVo(dto, SurveyContactGroupVo.class)));
    }

    /**
     * 详情
     */
    @SaCheckPermission("survey:object:group:list")
    @GetMapping("/{id}")
    public R<SurveyContactGroupVo> getInfo(@PathVariable Long id) {
        return R.ok(VoConverter.toVo(surveyContactGroupService.get(id), SurveyContactGroupVo.class));
    }
    /**
     * 新增
     */
    @SaCheckPermission("survey:object:group:edit")
    @Log(title = "联系人组", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<Long> add(@Validated @RequestBody SurveyContactGroupVo reqVo) {
        return R.ok(surveyContactGroupService.save(VoConverter.toDto(reqVo, SurveyContactGroupDto.class)));
    }

    /**
     * 修改
     */
    @SaCheckPermission("survey:object:group:edit")
    @Log(title = "联系人组", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping
    public R<Void> edit(@Validated @RequestBody SurveyContactGroupVo reqVo) {
        surveyContactGroupService.update(VoConverter.toDto(reqVo, SurveyContactGroupDto.class));
        return R.ok();
    }

    /**
     * 删除
     */
    @SaCheckPermission("survey:object:group:edit")
    @Log(title = "联系人组", businessType = BusinessType.DELETE)
    @RepeatSubmit()
    @DeleteMapping("/{ids}")
    public R<Void> remove(@PathVariable List<Long> ids) {
        surveyContactGroupService.remove(ids);
        return R.ok();
    }
}
