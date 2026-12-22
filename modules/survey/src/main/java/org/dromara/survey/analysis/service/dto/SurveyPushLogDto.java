package org.dromara.survey.analysis.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.analysis.domain.SurveyPushLog;

/**
 * survey_push_log DTO
 */
@Data
@AutoMapper(target = SurveyPushLog.class)
public class SurveyPushLogDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private Long taskId;
    private Long dashboardId;
    private Date pushTime;
    private String channelCode;
    private Integer receiverCount;
    private Integer result;
    private String errorMsg;
}
