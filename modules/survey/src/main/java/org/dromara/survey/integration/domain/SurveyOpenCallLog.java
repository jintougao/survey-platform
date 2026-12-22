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
 * survey_open_call_log 实体（由 DDL 生成）
 */
@Data
@TableName("survey_open_call_log")
public class SurveyOpenCallLog implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** AppKey */
    @TableField("app_key")
    private String appKey;
    /** 接口路径 */
    @TableField("api_path")
    private String apiPath;
    /** HTTP 方法 */
    private String method;
    /** 请求时间 */
    @TableField("request_time")
    private Date requestTime;
    /** 响应状态码 */
    @TableField("response_status")
    private Integer responseStatus;
    /** 耗时（毫秒） */
    @TableField("cost_ms")
    private Integer costMs;
    /** 客户端 IP */
    @TableField("client_ip")
    private String clientIp;
    /** 请求摘要 */
    @TableField("req_summary")
    private String reqSummary;
}
