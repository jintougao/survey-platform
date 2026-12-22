package org.dromara.survey.integration.controller.web.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.integration.service.dto.SurveyWebhookConfigDto;

/**
 * SurveyWebhookConfig VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyWebhookConfigDto.class)
public class SurveyWebhookConfigVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private String callbackUrl;
    private String signSecret;
    private String events;
    private Integer enabled;
}
