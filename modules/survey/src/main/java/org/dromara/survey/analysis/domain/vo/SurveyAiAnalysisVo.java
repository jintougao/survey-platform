package org.dromara.survey.analysis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.analysis.domain.dto.SurveyAiAnalysisDto;

/**
 * SurveyAiAnalysis VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyAiAnalysisDto.class)
public class SurveyAiAnalysisVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 主键ID
     */
    private Long id;
    /**
     * 分析对象问卷 id（可空=全部问卷）
     */
    private Long surveyId;
    /**
     * 分析对象版本 id（可空）
     */
    private Long versionId;
    /**
     * 范围：1 全院 2 科室
     */
    private Integer scopeType;
    /**
     * 科室 id（scope_type=2）
     */
    private Long deptId;
    /**
     * 期间类型：1 月 2 季 3 年
     */
    private Integer periodType;
    /**
     * 期间：2026-11 / 2026Q4 / 2026
     */
    private String period;
    /**
     * 0 生成中 1 完成 2 失败
     */
    private Integer status;
    /**
     * 1 示例结果（未接模型） 0 真实模型结果
     */
    private Integer sampleFlag;
    /**
     * 情感分布/主题聚类/归因/优先级/代表语句
     */
    private String resultJson;
    /**
     * 生成的 PDF 报告（survey_file）
     */
    private Long reportFileId;
    /**
     * 模型标识
     */
    private String modelName;
}
