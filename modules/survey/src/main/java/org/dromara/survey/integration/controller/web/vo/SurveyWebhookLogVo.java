package org.dromara.survey.integration.controller.web.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.integration.service.dto.SurveyWebhookLogDto;

/**
 * SurveyWebhookLog VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyWebhookLogDto.class)
public class SurveyWebhookLogVo implements Serializable {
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
