package org.dromara.survey.integration.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.integration.domain.SurveyOpenApp;

/**
 * survey_open_app DTO
 */
@Data
@AutoMapper(target = SurveyOpenApp.class)
public class SurveyOpenAppDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private String appName;
    private String appKey;
    private String appSecret;
    private String ipWhitelist;
    private Integer rateLimitPerMin;
    private Integer status;
    private Date expireTime;
    private String remarks;
}
