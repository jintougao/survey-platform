package org.dromara.survey.integration.controller.web.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.integration.service.dto.SurveyEventOutboxDto;

/**
 * SurveyEventOutbox VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyEventOutboxDto.class)
public class SurveyEventOutboxVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private String eventType;
    private String aggregateId;
    private String payload;
    private Integer status;
    private Integer retryCount;
    private Date nextRetryTime;
    private Date createTime;
    private Date sentTime;
}
