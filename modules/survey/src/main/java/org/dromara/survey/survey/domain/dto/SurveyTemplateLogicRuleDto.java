package org.dromara.survey.survey.domain.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 模板逻辑规则 DTO（模板快照传递用）
 */
@Data
public class SurveyTemplateLogicRuleDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;
    /** 模板ID */
    private Long templateId;
    /** 模板版本ID（规则随版本冻结） */
    private Long versionId;
    /** 版本号 */
    private Integer versionNo;
    /** 1跳题 2选项关联 3题目关联 */
    private Integer ruleType;
    /** 规则名称/说明 */
    private String ruleName;
    /** 源题目ID（模板题目ID，survey_template_version_question.id；须为选择型0/1/4） */
    private Long srcQuestionId;
    /** 源题目序号（冗余，便于排序与校验） */
    private Integer srcQuestionNo;
    /** 触发选项JSON数组:["A","B"]；跳题/题目关联必填；选项关联为空=源题全部已选项 */
    private String srcOptionKeys;
    /** 目标题目ID（模板题目ID，survey_template_version_question.id）；跳题直接结束时为空 */
    private Long targetQuestionId;
    /** 目标题目序号；跳题直接结束时为空 */
    private Integer targetQuestionNo;
    /** 仅rule_type=1:1直接结束问卷 0否 */
    private Integer jumpEndFlag;
}
