package org.dromara.survey.analysis.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.analysis.domain.SurveyAiAnalysis;

/**
 * survey_ai_analysis DTO
 */
@Data
@AutoMapper(target = SurveyAiAnalysis.class)
public class SurveyAiAnalysisDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private Long surveyId;
    private Long versionId;
    private Integer scopeType;
    private Long deptId;
    private Integer periodType;
    private String period;
    private Integer status;
    private Integer sampleFlag;
    private String resultJson;
    private Long reportFileId;
    private String modelName;
}
