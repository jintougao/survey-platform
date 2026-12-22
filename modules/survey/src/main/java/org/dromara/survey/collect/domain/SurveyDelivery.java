package org.dromara.survey.collect.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;
import java.util.Date;

/**
 * survey_delivery 实体（由 DDL 生成）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_delivery")
public class SurveyDelivery extends SurveyBaseEntity {

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 问卷 id */
    @TableField("survey_id")
    private Long surveyId;
    /** 锁定版本 id（须为生效版本） */
    @TableField("version_id")
    private Long versionId;
    /** 任务名称 */
    @TableField("task_name")
    private String taskName;
    /** 投放对象 1 患者（对外） 2 员工（对内） */
    @TableField("target_type")
    private Integer targetType;
    /** 定性范围：JSON：{deptIds:[], tags:[], filters:[...], userIds?:[],  customFields:{}} */
    @TableField("target_scope")
    private String targetScope;
    /** 有序渠道：H5_QR,SMS,WECOM,... */
    @TableField("channel_codes")
    private String channelCodes;
    /** 1 长期 2 一次性 3 周期 */
    @TableField("period_type")
    private Integer periodType;
    /** 1 周 2 月 3 季 4 年（周期） */
    @TableField("cycle_type")
    private Integer cycleType;
    /** 投放窗口起（可空=长期） */
    @TableField("start_time")
    private Date startTime;
    /** 投放窗口止（可空=长期） */
    @TableField("end_time")
    private Date endTime;
    /** 目标回收量（回收量 >= 该值停止投放） */
    @TableField("sample_target")
    private Integer sampleTarget;
    /** 回收量上限（可选，<= 该值停止） */
    @TableField("sample_max")
    private Integer sampleMax;
    /** 最低样本阈值（提示用） */
    @TableField("sample_min")
    private Integer sampleMin;
    /** 0 沿用问卷默认 1 完全匿名 2 半匿名 3 可追溯实名 */
    @TableField("anonymous_override")
    private Integer anonymousOverride;
    /** 1 立即手动 2 定时 3 条件 4 业务事件（触发规则生成） */
    @TableField("trigger_type")
    private Integer triggerType;
    /** 定时下发时间 */
    @TableField("trigger_time")
    private Date triggerTime;
    /** 条件 JSON（trigger_type=3） */
    @TableField("trigger_condition")
    private String triggerCondition;
    /** 来源触发规则（可空） */
    @TableField("rule_id")
    private Long ruleId;
    /** 1 正常投放 2 工单复测 */
    @TableField("biz_type")
    private Integer bizType;
    /** 复测来源工单 id（biz_type=2 时必填） */
    @TableField("source_ticket_id")
    private Long sourceTicketId;
    /** 0 草稿 1 待生效 2 投放中 3 已停止 4 已达标 5 已结束 9 已取消 */
    private Integer status;
    /** 已回收计数冗余（含无效；提交事件 + 定时对账维护） */
    @TableField("answer_count")
    private Integer answerCount;
    /** 有效回收计数（valid_flag=1；样本达标默认按此计数） */
    @TableField("valid_answer_count")
    private Integer validAnswerCount;
    /** 触达人数冗余（可选） */
    @TableField("reach_count")
    private Integer reachCount;
}
