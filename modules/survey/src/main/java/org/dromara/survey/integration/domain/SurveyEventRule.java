package org.dromara.survey.integration.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;

/**
 * survey_event_rule 实体（由 DDL 生成）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_event_rule")
public class SurveyEventRule extends SurveyBaseEntity {

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 规则名称 */
    @TableField("rule_name")
    private String ruleName;
    /** 事件编码（如 VISIT_END / DISCHARGE_SETTLE） */
    @TableField("event_code")
    private String eventCode;
    /** 来源系统 */
    @TableField("source_system")
    private String sourceSystem;
    /** 1 发起问卷 2 创建工单 3 推送 OA 闭环通知... */
    @TableField("action_type")
    private Integer actionType;
    /** 目标 id（问卷/投放/模板） */
    @TableField("target_id")
    private Long targetId;
    /** 条件 JSON（原文档字段名 condition；condition 为 MySQL 保留字故改名） */
    @TableField("condition_json")
    private String conditionJson;
    /** 1 启用 0 停用 */
    private Integer enabled;
}
