package org.dromara.survey.engine.logic;

import java.util.List;

/**
 * 逻辑规则（引擎纯模型，对应 survey_logic_rule 行）
 * <p>src/target 引用版本题目ID（survey_version_question.id），题号用于按题序定位。</p>
 *
 * @param ruleType         规则类型：1跳题 2选项关联 3题目关联
 * @param srcQuestionId    源题目ID
 * @param srcQuestionNo    源题序号
 * @param srcOptionKeys    触发/限定选项 key 列表（选项关联可空）
 * @param targetQuestionId 目标题目ID（跳题终态可空）
 * @param targetQuestionNo 目标题序号（跳题终态可空）
 * @param jumpEndFlag      跳题终态标记
 */
public record LogicRule(int ruleType, Long srcQuestionId, Integer srcQuestionNo, List<String> srcOptionKeys,
                        Long targetQuestionId, Integer targetQuestionNo, boolean jumpEndFlag) {

    public static final int JUMP = 1;
    public static final int OPTION_LINK = 2;
    public static final int QUESTION_LINK = 3;
}
