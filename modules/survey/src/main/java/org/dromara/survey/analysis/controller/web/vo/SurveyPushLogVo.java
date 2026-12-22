package org.dromara.survey.analysis.controller.web.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.analysis.service.dto.SurveyPushLogDto;

/**
 * SurveyPushLog VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyPushLogDto.class)
public class SurveyPushLogVo implements Serializable {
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
