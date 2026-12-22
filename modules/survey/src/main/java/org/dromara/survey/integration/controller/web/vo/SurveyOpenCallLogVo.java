package org.dromara.survey.integration.controller.web.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.integration.service.dto.SurveyOpenCallLogDto;

/**
 * SurveyOpenCallLog VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyOpenCallLogDto.class)
public class SurveyOpenCallLogVo implements Serializable {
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
