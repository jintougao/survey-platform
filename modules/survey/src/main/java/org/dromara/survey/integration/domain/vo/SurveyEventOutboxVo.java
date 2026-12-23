package org.dromara.survey.integration.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.integration.domain.dto.SurveyEventOutboxDto;

/**
 * SurveyEventOutbox VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyEventOutboxDto.class)
public class SurveyEventOutboxVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 主键ID
     */
    private Long id;
    /**
     * 事件类型
     */
    private String eventType;
    /**
     * 聚合根 id
     */
    private String aggregateId;
    /**
     * 事件载荷 JSON
     */
    private String payload;
    /**
     * 0 待发送 1 已发送 2 失败
     */
    private Integer status;
    /**
     * 重试次数
     */
    private Integer retryCount;
    /**
     * 下次重试时间
     */
    private Date nextRetryTime;
    /**
     * 创建时间
     */
    private Date createTime;
    /**
     * 发送时间
     */
    private Date sentTime;
}
