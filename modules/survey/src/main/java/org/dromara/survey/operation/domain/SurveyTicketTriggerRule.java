package org.dromara.survey.operation.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;

/**
 * survey_ticket_trigger_rule 实体（由 DDL 生成）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_ticket_trigger_rule")
public class SurveyTicketTriggerRule extends SurveyBaseEntity {

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 规则编码（R01 差评答卷 / R02 AI 文本 / R03 旅程节点 / R04 报告结论 / R06 系统通知...，唯一） */
    @TableField("rule_code")
    private String ruleCode;
    /** 规则名称 */
    @TableField("rule_name")
    private String ruleName;
    /** 触发源（对应 source_type：2/3/4/5/7） */
    @TableField("trigger_source")
    private Integer triggerSource;
    /** 阈值与条件配置：如 {questionIds:[], lowScore:2, promptScore:3, negativeRatio:0.3, minSamples:30, nodeScore:60, journeyId:null} */
    @TableField("condition_json")
    private String conditionJson;
    /** 1 自动建单 2 仅提示 3 关闭（默认 R01-R03 为 2，R04 仅人工） */
    @TableField("action_mode")
    private Integer actionMode;
    /** 1 整改工单 2 通知工单 */
    @TableField("ticket_type")
    private Integer ticketType;
    /** 1 一般 2 紧急 */
    private Integer priority;
    /** 默认整改期限天数 */
    @TableField("due_days")
    private Integer dueDays;
    /** 1 来源科室 2 问卷归属科室 3 指定科室（resp_dept_id）；缺省按 1->2 回退 */
    @TableField("resp_dept_strategy")
    private Integer respDeptStrategy;
    /** 指定责任科室（可空） */
    @TableField("resp_dept_id")
    private Long respDeptId;
    /** 1 启用 0 停用 */
    private Integer enabled;
}
