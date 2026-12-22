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
