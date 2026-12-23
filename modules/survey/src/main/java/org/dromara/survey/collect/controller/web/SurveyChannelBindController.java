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
import org.dromara.survey.collect.domain.vo.SurveyChannelBindVo;
import org.dromara.survey.collect.service.ISurveyChannelBindService;
import org.dromara.survey.collect.domain.dto.SurveyChannelBindDto;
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
 * 渠道承载配置
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/web/survey/channel/bind")
public class SurveyChannelBindController extends BaseController {

    private final ISurveyChannelBindService surveyChannelBindService;

    /**
     * 分页
     */
    @SaCheckPermission("survey:channel:list")
    @GetMapping("/page")
    public TableDataInfo<SurveyChannelBindVo> page(SurveyChannelBindVo reqVo, PageQuery pageQuery) {
        Page<SurveyChannelBindDto> page = surveyChannelBindService.page(VoConverter.toDto(reqVo, SurveyChannelBindDto.class), pageQuery);
        return TableDataInfo.build(page.convert(dto -> VoConverter.toVo(dto, SurveyChannelBindVo.class)));
    }

    /**
     * 详情
     */
    @SaCheckPermission("survey:channel:list")
    @GetMapping("/{id}")
    public R<SurveyChannelBindVo> getInfo(@PathVariable Long id) {
        return R.ok(VoConverter.toVo(surveyChannelBindService.get(id), SurveyChannelBindVo.class));
    }
    /**
     * 新增
     */
    @SaCheckPermission("survey:channel:edit")
    @Log(title = "渠道承载配置", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<Long> add(@Validated @RequestBody SurveyChannelBindVo reqVo) {
        return R.ok(surveyChannelBindService.save(VoConverter.toDto(reqVo, SurveyChannelBindDto.class)));
    }

    /**
     * 修改
     */
    @SaCheckPermission("survey:channel:edit")
    @Log(title = "渠道承载配置", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping
    public R<Void> edit(@Validated @RequestBody SurveyChannelBindVo reqVo) {
        surveyChannelBindService.update(VoConverter.toDto(reqVo, SurveyChannelBindDto.class));
        return R.ok();
    }

    /**
     * 删除
     */
    @SaCheckPermission("survey:channel:edit")
    @Log(title = "渠道承载配置", businessType = BusinessType.DELETE)
    @RepeatSubmit()
    @DeleteMapping("/{ids}")
    public R<Void> remove(@PathVariable List<Long> ids) {
        surveyChannelBindService.remove(ids);
        return R.ok();
    }
}
