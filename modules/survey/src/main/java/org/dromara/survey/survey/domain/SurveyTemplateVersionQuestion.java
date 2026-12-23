package org.dromara.survey.survey.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;

/**
 * survey_template_version_question 实体（由 DDL 生成）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_template_version_question")
public class SurveyTemplateVersionQuestion extends SurveyBaseEntity {

    /**
     * 主键ID（模板题目ID）
     */
    @TableId("id")
    private Long id;

    /**
     * 模板ID
     */
    @TableField("template_id")
    private Long templateId;

    /**
     * 模板版本ID
     */
    @TableField("version_id")
    private Long versionId;

    /**
     * 版本号冗余
     */
    @TableField("version_no")
    private Integer versionNo;

    /**
     * 题目库题目ID（question.id；共享不可变题目内容）
     */
    @TableField("question_id")
    private Long questionId;

    /**
     * 模板内序号（应用层校验唯一）
     */
    @TableField("question_no")
    private Integer questionNo;

    /**
     * 题目码号（如 Q-01，仅展示/导出）
     */
    @TableField("question_code")
    private String questionCode;

    /**
     * 是否必答：1是 0否
     */
    private Integer required;

    /**
     * 条件规则JSON（同survey_version_question.rule_json）
     */
    @TableField("rule_json")
    private String ruleJson;

    /**
     * 是否配置逻辑:1是 0否（模板逻辑规则：作为源题或目标题出现时置 1）
     */
    @TableField("logic_flag")
    private Integer logicFlag;

    /**
     * 温馨提醒文案（提交前统一提醒）
     */
    @TableField("reminder_text")
    private String reminderText;

    /**
     * 关联科室 JSON:[{deptId,deptName}]
     */
    @TableField("related_depts")
    private String relatedDepts;

    /**
     * 归属部门ID（可选，随行快照）
     */
    @TableField("dept_id")
    private Long deptId;

    /**
     * 归属部门名称（可选，随行快照）
     */
    @TableField("dept_name")
    private String deptName;

    /**
     * 排序号
     */
    @TableField("sort_order")
    private Integer sortOrder;

    /**
     * 启用状态：0启用 1停用 9删除
     */
    private Integer enable;
}
