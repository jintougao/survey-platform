package org.dromara.survey.analysis.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.analysis.domain.SurveyReport;

/**
 * survey_report DTO
 */
@Data
@AutoMapper(target = SurveyReport.class)
public class SurveyReportDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private String reportName;
    private Integer analysisType;
    private Integer scopeType;
    private Long scopeDeptId;
    private String scopeDeptName;
    private Long surveyId;
    private Integer periodType;
    private String period;
    private Integer status;
    private Integer sampleFlag;
    private String content;
    private Integer manualEdited;
    private Long fileId;
    private String modelName;
    private Date finishedTime;
}
