package org.dromara.survey.survey.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;

/**
 * 问卷逻辑规则表 survey_logic_rule（版本维度，随版本冻结）
 * <p>src_question_id / target_question_id 均为版本题目ID（survey_version_question.id）。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_logic_rule")
public class SurveyLogicRule extends SurveyBaseEntity {

    /**
     * 主键ID
     */
    @TableId("id")
    private Long id;

    /**
     * 问卷ID
     */
    private Long surveyId;

    /**
     * 版本ID
     */
    private Long versionId;

    /**
     * 版本号
     */
    private Integer versionNo;

    /**
     * 规则类型：1跳题 2选项关联 3题目关联
     */
    private Integer ruleType;

    /**
     * 规则名称/说明
     */
    private String ruleName;

    /**
     * 源题目ID（版本题目ID，须为选择型0/1/4）
     */
    private Long srcQuestionId;

    /**
     * 源题目序号（冗余）
     */
    private Integer srcQuestionNo;

    /**
     * 触发选项JSON数组，如 ["A","B"]；选项关联可空
     */
    private String srcOptionKeys;

    /**
     * 目标题目ID（版本题目ID）；跳题直接结束时为空
     */
    private Long targetQuestionId;

    /**
     * 目标题目序号；跳题直接结束时为空
     */
    private Integer targetQuestionNo;

    /**
     * 仅跳题：1直接结束问卷 0否
     */
    private Integer jumpEndFlag;
}
