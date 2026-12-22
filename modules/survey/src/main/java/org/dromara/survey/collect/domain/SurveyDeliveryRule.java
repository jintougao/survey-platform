package org.dromara.survey.collect.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;

/**
 * survey_delivery_rule 实体（由 DDL 生成）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_delivery_rule")
public class SurveyDeliveryRule extends SurveyBaseEntity {

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 目标问卷 id */
    @TableField("survey_id")
    private Long surveyId;
    /** 目标版本 id */
    @TableField("version_id")
    private Long versionId;
    /** 规则名称 */
    @TableField("rule_name")
    private String ruleName;
    /** 触发事件（字典 survey_trigger_event） */
    @TableField("trigger_event")
    private String triggerEvent;
    /** 触发条件 JSON（可空） */
    @TableField("trigger_condition")
    private String triggerCondition;
    /** 渠道顺序（多选、有序，失败自动切换下一个） */
    @TableField("channel_order")
    private String channelOrder;
    /** 触发延迟（小时） */
    @TableField("delay_hours")
    private Integer delayHours;
    /** 去重间隔（天） */
    @TableField("dedup_interval_days")
    private Integer dedupIntervalDays;
    /** 1 启用 0 停用 */
    private Integer enabled;
}
