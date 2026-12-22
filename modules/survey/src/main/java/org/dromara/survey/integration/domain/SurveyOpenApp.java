package org.dromara.survey.integration.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;
import java.util.Date;

/**
 * survey_open_app 实体（由 DDL 生成）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_open_app")
public class SurveyOpenApp extends SurveyBaseEntity {

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 应用名称 */
    @TableField("app_name")
    private String appName;
    /** AppKey（唯一） */
    @TableField("app_key")
    private String appKey;
    /** AppSecret（加密） */
    @TableField("app_secret")
    private String appSecret;
    /** IP 白名单 */
    @TableField("ip_whitelist")
    private String ipWhitelist;
    /** 每分钟限流 */
    @TableField("rate_limit_per_min")
    private Integer rateLimitPerMin;
    /** 0 启用 1 停用 9 删除 */
    private Integer status;
    /** 过期时间 */
    @TableField("expire_time")
    private Date expireTime;
    /** 备注 */
    private String remarks;
}
