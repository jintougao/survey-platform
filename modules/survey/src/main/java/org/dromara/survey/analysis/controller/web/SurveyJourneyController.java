package org.dromara.survey.analysis.controller.web;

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
import org.dromara.survey.analysis.domain.vo.SurveyJourneyVo;
import org.dromara.survey.analysis.service.ISurveyJourneyService;
import org.dromara.survey.analysis.domain.dto.SurveyJourneyDto;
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
 * 患者旅程
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/web/journey")
public class SurveyJourneyController extends BaseController {

    private final ISurveyJourneyService surveyJourneyService;

    /**
     * 分页
     */
    @SaCheckPermission("survey:journey:list")
    @GetMapping("/page")
    public TableDataInfo<SurveyJourneyVo> page(SurveyJourneyVo reqVo, PageQuery pageQuery) {
        Page<SurveyJourneyDto> page = surveyJourneyService.page(VoConverter.toDto(reqVo, SurveyJourneyDto.class), pageQuery);
        return TableDataInfo.build(page.convert(dto -> VoConverter.toVo(dto, SurveyJourneyVo.class)));
    }

    /**
     * 详情
     */
    @SaCheckPermission("survey:journey:list")
    @GetMapping("/{id}")
    public R<SurveyJourneyVo> getInfo(@PathVariable Long id) {
        return R.ok(VoConverter.toVo(surveyJourneyService.get(id), SurveyJourneyVo.class));
    }
    /**
     * 新增
     */
    @SaCheckPermission("survey:journey:add")
    @Log(title = "患者旅程", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<Long> add(@Validated @RequestBody SurveyJourneyVo reqVo) {
        return R.ok(surveyJourneyService.save(VoConverter.toDto(reqVo, SurveyJourneyDto.class)));
    }

    /**
     * 修改
     */
    @SaCheckPermission("survey:journey:add")
    @Log(title = "患者旅程", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping
    public R<Void> edit(@Validated @RequestBody SurveyJourneyVo reqVo) {
        surveyJourneyService.update(VoConverter.toDto(reqVo, SurveyJourneyDto.class));
        return R.ok();
    }

    /**
     * 删除
     */
    @SaCheckPermission("survey:journey:remove")
    @Log(title = "患者旅程", businessType = BusinessType.DELETE)
    @RepeatSubmit()
    @DeleteMapping("/{ids}")
    public R<Void> remove(@PathVariable List<Long> ids) {
        surveyJourneyService.remove(ids);
        return R.ok();
    }
}
