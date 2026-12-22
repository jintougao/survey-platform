package org.dromara.survey.collect.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * survey_delivery_log 实体（由 DDL 生成）
 */
@Data
@TableName("survey_delivery_log")
public class SurveyDeliveryLog implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 关联投放任务（可空） */
    @TableField("delivery_id")
    private Long deliveryId;
    /** 关联触发规则（可空） */
    @TableField("rule_id")
    private Long ruleId;
    /** 批次号（幂等） */
    @TableField("batch_no")
    private String batchNo;
    /** 渠道：SMS/WECOM/OA_TODO/WECHAT_MP/ALIPAY/IN_APP... */
    @TableField("channel_code")
    private String channelCode;
    /** TODO / SMS / PUSH / TRIGGER / REMIND */
    private String action;
    /** 目标数 */
    @TableField("target_count")
    private Integer targetCount;
    /** 成功数 */
    @TableField("success_count")
    private Integer successCount;
    /** 失败数 */
    @TableField("fail_count")
    private Integer failCount;
    /** 0 处理中 1 成功 2 部分失败 3 失败 */
    private Integer status;
    /** 内容摘要（短信内容脱敏摘要） */
    @TableField("content_summary")
    private String contentSummary;
    /** 触达去重键（规则+主体+渠道） */
    @TableField("dedup_key")
    private String dedupKey;
    /** 下发人 id */
    @TableField("operator_id")
    private Long operatorId;
    /** 下发人姓名 */
    @TableField("operator_name")
    private String operatorName;
    /** 开始时间 */
    @TableField("start_time")
    private Date startTime;
    /** 结束时间 */
    @TableField("end_time")
    private Date endTime;
    /** 失败摘要 */
    @TableField("error_msg")
    private String errorMsg;
    /** 记录时间 */
    @TableField("create_time")
    private Date createTime;
}
