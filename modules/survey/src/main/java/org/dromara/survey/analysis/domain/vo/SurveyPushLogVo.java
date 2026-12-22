package org.dromara.survey.analysis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.analysis.domain.dto.SurveyPushLogDto;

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
