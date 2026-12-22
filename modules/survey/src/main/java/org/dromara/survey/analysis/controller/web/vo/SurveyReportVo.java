package org.dromara.survey.analysis.controller.web.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.analysis.service.dto.SurveyReportDto;

/**
 * SurveyReport VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyReportDto.class)
public class SurveyReportVo implements Serializable {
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
