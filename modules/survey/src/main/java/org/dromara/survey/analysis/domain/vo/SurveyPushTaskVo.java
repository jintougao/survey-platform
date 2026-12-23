package org.dromara.survey.analysis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.analysis.domain.dto.SurveyPushTaskDto;

/**
 * SurveyPushTask VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyPushTaskDto.class)
public class SurveyPushTaskVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 主键ID
     */
    private Long id;
    /**
     * 看板 id
     */
    private Long dashboardId;
    /**
     * 推送渠道（1 企业微信）
     */
    private String channelCode;
    /**
     * 接收范围
     */
    private String receiveScope;
    /**
     * 定时表达式
     */
    private String cron;
    /**
     * 下次执行时间
     */
    private Date nextRunTime;
    /**
     * 0 正常 1 停用
     */
    private Integer status;
}
