package org.dromara.survey.integration.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;

/**
 * survey_webhook_config 实体（由 DDL 生成）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_webhook_config")
public class SurveyWebhookConfig extends SurveyBaseEntity {

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 回调地址 */
    @TableField("callback_url")
    private String callbackUrl;
    /** 签名密钥（加密） */
    @TableField("sign_secret")
    private String signSecret;
    /** 订阅事件（如 survey.submit,ticket.closed,sample.reached） */
    private String events;
    /** 1 启用 0 停用 */
    private Integer enabled;
}
