package org.dromara.survey.engine.logic;

import java.util.List;

/**
 * 逻辑路径计算题目模型（按 questionNo 升序传入）
 *
 * @param id           版本题目ID
 * @param questionNo   卷内题号
 * @param questionType 题型枚举值
 * @param required     基础必答
 * @param optionKeys   基础选项 key 列表（选择题/排序题候选项，非选项题为空列表）
 * @param ruleJson     条件规则 JSON（rule_json，可空）
 */
public record LogicQuestion(Long id, int questionNo, int questionType, boolean required,
                            List<String> optionKeys, String ruleJson) {
}
