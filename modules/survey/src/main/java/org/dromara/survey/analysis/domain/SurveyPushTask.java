package org.dromara.survey.analysis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;
import java.util.Date;

/**
 * survey_push_task 实体（由 DDL 生成）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_push_task")
public class SurveyPushTask extends SurveyBaseEntity {

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 看板 id */
    @TableField("dashboard_id")
    private Long dashboardId;
    /** 推送渠道（1 企业微信） */
    @TableField("channel_code")
    private String channelCode;
    /** 接收范围 */
    @TableField("receive_scope")
    private String receiveScope;
    /** 定时表达式 */
    private String cron;
    /** 下次执行时间 */
    @TableField("next_run_time")
    private Date nextRunTime;
    /** 0 正常 1 停用 */
    private Integer status;
}
