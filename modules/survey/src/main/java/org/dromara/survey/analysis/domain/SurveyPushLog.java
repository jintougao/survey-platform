package org.dromara.survey.analysis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * survey_push_log 实体（由 DDL 生成）
 */
@Data
@TableName("survey_push_log")
public class SurveyPushLog implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 推送任务 id */
    @TableField("task_id")
    private Long taskId;
    /** 看板 id */
    @TableField("dashboard_id")
    private Long dashboardId;
    /** 推送时间 */
    @TableField("push_time")
    private Date pushTime;
    /** 推送渠道 */
    @TableField("channel_code")
    private String channelCode;
    /** 接收人数 */
    @TableField("receiver_count")
    private Integer receiverCount;
    /** 0 成功 1 失败 */
    private Integer result;
    /** 失败摘要 */
    @TableField("error_msg")
    private String errorMsg;
}
