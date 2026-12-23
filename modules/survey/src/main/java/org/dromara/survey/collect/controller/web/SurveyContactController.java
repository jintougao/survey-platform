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
import org.dromara.survey.collect.domain.vo.SurveyContactVo;
import org.dromara.survey.collect.service.ISurveyContactService;
import org.dromara.survey.collect.domain.dto.SurveyContactDto;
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
 * 联系人名单
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/web/object/contact")
public class SurveyContactController extends BaseController {

    private final ISurveyContactService surveyContactService;

    /**
     * 分页
     */
    @SaCheckPermission("survey:object:contact:list")
    @GetMapping("/page")
    public TableDataInfo<SurveyContactVo> page(SurveyContactVo reqVo, PageQuery pageQuery) {
        Page<SurveyContactDto> page = surveyContactService.page(VoConverter.toDto(reqVo, SurveyContactDto.class), pageQuery);
        return TableDataInfo.build(page.convert(dto -> VoConverter.toVo(dto, SurveyContactVo.class)));
    }

    /**
     * 详情
     */
    @SaCheckPermission("survey:object:contact:list")
    @GetMapping("/{id}")
    public R<SurveyContactVo> getInfo(@PathVariable Long id) {
        return R.ok(VoConverter.toVo(surveyContactService.get(id), SurveyContactVo.class));
    }
    /**
     * 新增
     */
    @SaCheckPermission("survey:object:contact:edit")
    @Log(title = "联系人名单", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<Long> add(@Validated @RequestBody SurveyContactVo reqVo) {
        return R.ok(surveyContactService.save(VoConverter.toDto(reqVo, SurveyContactDto.class)));
    }

    /**
     * 修改
     */
    @SaCheckPermission("survey:object:contact:edit")
    @Log(title = "联系人名单", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping
    public R<Void> edit(@Validated @RequestBody SurveyContactVo reqVo) {
        surveyContactService.update(VoConverter.toDto(reqVo, SurveyContactDto.class));
        return R.ok();
    }

    /**
     * 删除
     */
    @SaCheckPermission("survey:object:contact:edit")
    @Log(title = "联系人名单", businessType = BusinessType.DELETE)
    @RepeatSubmit()
    @DeleteMapping("/{ids}")
    public R<Void> remove(@PathVariable List<Long> ids) {
        surveyContactService.remove(ids);
        return R.ok();
    }
}
