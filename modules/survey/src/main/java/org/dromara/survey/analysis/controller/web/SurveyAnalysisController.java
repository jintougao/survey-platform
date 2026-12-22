package org.dromara.survey.analysis.controller.web;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.survey.analysis.service.ISurveyAnalysisService;
import org.dromara.survey.analysis.service.dto.DeptCompareDto;
import org.dromara.survey.analysis.service.dto.MultiDimOverviewDto;
import org.dromara.survey.analysis.service.dto.MultiDimQueryDto;
import org.dromara.survey.analysis.service.dto.SurveyAiAnalysisDto;
import org.dromara.survey.analysis.service.dto.SurveyTrendDto;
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

    @SaCheckPermission("survey:analysis:view")
    @PostMapping("/multi-dim/overview")
    public R<MultiDimOverviewDto> overview(@RequestBody MultiDimQueryDto query) {
        return R.ok(analysisService.overview(query));
    }

    @SaCheckPermission("survey:analysis:view")
    @PostMapping("/multi-dim/trend")
    public R<List<SurveyTrendDto>> trend(@RequestBody MultiDimQueryDto query) {
        return R.ok(analysisService.trend(query));
    }

    @SaCheckPermission("survey:analysis:view")
    @PostMapping("/multi-dim/dept-compare")
    public R<List<DeptCompareDto>> deptCompare(@RequestBody MultiDimQueryDto query) {
        return R.ok(analysisService.deptCompare(query));
    }

    @SaCheckPermission("survey:analysis:view")
    @PostMapping("/cross")
    public R<Map<String, Object>> cross(@RequestBody MultiDimQueryDto query) {
        return R.ok(analysisService.cross(query));
    }

    @SaCheckPermission("survey:analysis:text:reanalyze")
    @PostMapping("/text/analyze")
    public R<Long> analyzeText(@RequestBody MultiDimQueryDto query) {
        return R.ok(analysisService.analyzeText(query == null ? null : query.getSurveyId(), null, null));
    }

    @SaCheckPermission("survey:analysis:text")
    @GetMapping("/text/result")
    public R<SurveyAiAnalysisDto> textResult(@RequestParam(required = false) Long id) {
        return R.ok(analysisService.textResult(id));
    }
}
