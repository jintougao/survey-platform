package org.dromara.survey.integration.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.integration.domain.SurveyWebhookLog;

/**
 * survey_webhook_log DTO
 */
@Data
@AutoMapper(target = SurveyWebhookLog.class)
public class SurveyWebhookLogDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private String event;
    private String callbackUrl;
    private Integer responseCode;
    private Integer costMs;
    private Integer result;
    private Integer retryCount;
    private Date createTime;
}
