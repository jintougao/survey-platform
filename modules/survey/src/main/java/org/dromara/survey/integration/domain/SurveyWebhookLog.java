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
 * survey_webhook_log 实体（由 DDL 生成）
 */
@Data
@TableName("survey_webhook_log")
public class SurveyWebhookLog implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 事件 */
    private String event;
    /** 回调地址 */
    @TableField("callback_url")
    private String callbackUrl;
    /** 响应码 */
    @TableField("response_code")
    private Integer responseCode;
    /** 耗时（毫秒） */
    @TableField("cost_ms")
    private Integer costMs;
    /** 0 成功 1 失败 */
    private Integer result;
    /** 重试次数 */
    @TableField("retry_count")
    private Integer retryCount;
    /** 时间 */
    @TableField("create_time")
    private Date createTime;
}
