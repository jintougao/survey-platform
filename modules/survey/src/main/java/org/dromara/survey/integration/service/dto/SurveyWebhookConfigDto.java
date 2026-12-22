package org.dromara.survey.integration.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.integration.domain.SurveyWebhookConfig;

/**
 * survey_webhook_config DTO
 */
@Data
@AutoMapper(target = SurveyWebhookConfig.class)
public class SurveyWebhookConfigDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private String callbackUrl;
    private String signSecret;
    private String events;
    private Integer enabled;
}
