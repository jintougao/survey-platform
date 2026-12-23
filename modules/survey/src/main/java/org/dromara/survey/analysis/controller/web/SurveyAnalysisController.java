package org.dromara.survey.analysis.controller.web;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.idempotent.annotation.RepeatSubmit;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.web.core.BaseController;
import org.dromara.survey.analysis.domain.dto.DeptCompareDto;
import org.dromara.survey.analysis.domain.dto.MultiDimOverviewDto;
import org.dromara.survey.analysis.domain.dto.MultiDimQueryDto;
import org.dromara.survey.analysis.domain.dto.SurveyAiAnalysisDto;
import org.dromara.survey.analysis.domain.dto.SurveyTrendDto;
import org.dromara.survey.analysis.domain.vo.DeptCompareVo;
import org.dromara.survey.analysis.domain.vo.MultiDimOverviewVo;
import org.dromara.survey.analysis.domain.vo.MultiDimQueryVo;
import org.dromara.survey.analysis.domain.vo.SurveyAiAnalysisVo;
import org.dromara.survey.analysis.domain.vo.SurveyTrendVo;
import org.dromara.survey.analysis.service.ISurveyAnalysisService;
import org.dromara.survey.support.crud.VoConverter;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 数据分析与洞察
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/web/analysis")
public class SurveyAnalysisController extends BaseController {

    private final ISurveyAnalysisService analysisService;

    /**
     * 多维分析总览（回收量、有效量、满意度均值等）
     */
    @SaCheckPermission("survey:analysis:view")
    @PostMapping("/multi-dim/overview")
    public R<MultiDimOverviewVo> overview(@Validated @RequestBody MultiDimQueryVo query) {
        MultiDimOverviewDto result = analysisService.overview(VoConverter.toDto(query, MultiDimQueryDto.class));
        return R.ok(VoConverter.toVo(result, MultiDimOverviewVo.class));
    }

    /**
     * 多维分析月度趋势
     */
    @SaCheckPermission("survey:analysis:view")
    @PostMapping("/multi-dim/trend")
    public R<List<SurveyTrendVo>> trend(@Validated @RequestBody MultiDimQueryVo query) {
        List<SurveyTrendDto> result = analysisService.trend(VoConverter.toDto(query, MultiDimQueryDto.class));
        return R.ok(VoConverter.toVoList(result, SurveyTrendVo.class));
    }

    /**
     * 科室对比分析
     */
    @SaCheckPermission("survey:analysis:view")
    @PostMapping("/multi-dim/dept-compare")
    public R<List<DeptCompareVo>> deptCompare(@Validated @RequestBody MultiDimQueryVo query) {
        List<DeptCompareDto> result = analysisService.deptCompare(VoConverter.toDto(query, MultiDimQueryDto.class));
        return R.ok(VoConverter.toVoList(result, DeptCompareVo.class));
    }

    /**
     * 交叉分析（维度 × 指标）
     */
    @SaCheckPermission("survey:analysis:view")
    @PostMapping("/cross")
    public R<Map<String, Object>> cross(@Validated @RequestBody MultiDimQueryVo query) {
        return R.ok(analysisService.cross(VoConverter.toDto(query, MultiDimQueryDto.class)));
    }

    /**
     * 开放题文本分析
     */
    @SaCheckPermission("survey:analysis:text:reanalyze")
    @Log(title = "AI 文本分析", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/text/analyze")
    public R<Long> analyzeText(@Validated @RequestBody MultiDimQueryVo query) {
        return R.ok(analysisService.analyzeText(query == null ? null : query.getSurveyId(), null, null));
    }

    /**
     * 查询文本分析结果
     */
    @SaCheckPermission("survey:analysis:text")
    @GetMapping("/text/result")
    public R<SurveyAiAnalysisVo> textResult(@RequestParam(required = false) Long id) {
        SurveyAiAnalysisDto dto = analysisService.textResult(id);
        return R.ok(VoConverter.toVo(dto, SurveyAiAnalysisVo.class));
    }
}
