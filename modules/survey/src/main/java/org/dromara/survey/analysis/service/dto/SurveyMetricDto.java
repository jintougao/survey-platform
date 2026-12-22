package org.dromara.survey.analysis.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.analysis.domain.SurveyMetric;

/**
 * survey_metric DTO
 */
@Data
@AutoMapper(target = SurveyMetric.class)
public class SurveyMetricDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private String metricCode;
    private String metricName;
    private Integer metricType;
    private Integer subjectScope;
    private Integer periodType;
    private String surveyIds;
    private Integer versionNo;
    private String formulaExpr;
    private String formulaItems;
    private Integer status;
}
