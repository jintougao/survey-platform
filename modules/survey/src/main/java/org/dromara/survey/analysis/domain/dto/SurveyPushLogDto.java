package org.dromara.survey.analysis.domain.dto;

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
    /** 主键ID */
    private Long id;
    /** 推送任务 id */
    private Long taskId;
    /** 看板 id */
    private Long dashboardId;
    /** 推送时间 */
    private Date pushTime;
    /** 推送渠道 */
    private String channelCode;
    /** 接收人数 */
    private Integer receiverCount;
    /** 0 成功 1 失败 */
    private Integer result;
    /** 失败摘要 */
    private String errorMsg;
}
