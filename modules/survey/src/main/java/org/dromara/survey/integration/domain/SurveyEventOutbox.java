package org.dromara.survey.integration.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * survey_event_outbox 实体（由 DDL 生成）
 */
@Data
@TableName("survey_event_outbox")
public class SurveyEventOutbox implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 事件类型 */
    @TableField("event_type")
    private String eventType;
    /** 聚合根 id */
    @TableField("aggregate_id")
    private String aggregateId;
    /** 事件载荷 JSON */
    private String payload;
    /** 0 待发送 1 已发送 2 失败 */
    private Integer status;
    /** 重试次数 */
    @TableField("retry_count")
    private Integer retryCount;
    /** 下次重试时间 */
    @TableField("next_retry_time")
    private Date nextRetryTime;
    /** 创建时间 */
    @TableField("create_time")
    private Date createTime;
    /** 发送时间 */
    @TableField("sent_time")
    private Date sentTime;
}
