package org.dromara.survey.analysis.service;

import org.dromara.survey.analysis.domain.dto.DeptCompareDto;
import org.dromara.survey.analysis.domain.dto.MultiDimOverviewDto;
import org.dromara.survey.analysis.domain.dto.MultiDimQueryDto;
import org.dromara.survey.analysis.domain.dto.SurveyAiAnalysisDto;
import org.dromara.survey.analysis.domain.dto.SurveyTrendDto;

import java.util.List;
import java.util.Map;

/**
 * 数据分析服务（多维统计 / 交叉分析 / 开放题文本分析）
 */
public interface ISurveyAnalysisService {

    /**
     * 查询多维分析总览
     */
    MultiDimOverviewDto overview(MultiDimQueryDto query);

    /**
     * 查询满意度月度趋势
     */
    List<SurveyTrendDto> trend(MultiDimQueryDto query);

    /**
     * 查询科室对比分析
     */
    List<DeptCompareDto> deptCompare(MultiDimQueryDto query);

    /** 交叉分析：维度 × 指标（默认满意度均值 + 回收量） */
    Map<String, Object> cross(MultiDimQueryDto query);

    /** 开放题文本分析（关键词归因；未接大模型时落示例分析结果） */
    Long analyzeText(Long surveyId, Integer periodType, String period);

    /**
     * 查询开放题文本分析结果
     */
    SurveyAiAnalysisDto textResult(Long id);
}
