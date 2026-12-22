package org.dromara.survey.analysis.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.analysis.domain.SurveyPushTask;

/**
 * survey_push_task DTO
 */
@Data
@AutoMapper(target = SurveyPushTask.class)
public class SurveyPushTaskDto implements Serializable {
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
