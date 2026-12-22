package org.dromara.survey.integration.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.integration.domain.SurveyOpenCallLog;

/**
 * survey_open_call_log DTO
 */
@Data
@AutoMapper(target = SurveyOpenCallLog.class)
public class SurveyOpenCallLogDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private String appKey;
    private String apiPath;
    private String method;
    private Date requestTime;
    private Integer responseStatus;
    private Integer costMs;
    private String clientIp;
    private String reqSummary;
}
