package org.dromara.survey.analysis.controller.web.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.analysis.service.dto.SurveyPushTaskDto;

/**
 * SurveyPushTask VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyPushTaskDto.class)
public class SurveyPushTaskVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private Long dashboardId;
    private String channelCode;
    private String receiveScope;
    private String cron;
    private Date nextRunTime;
    private Integer status;
}
