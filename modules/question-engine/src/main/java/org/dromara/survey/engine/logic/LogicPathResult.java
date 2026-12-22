package org.dromara.survey.engine.logic;

import java.util.List;
import java.util.Map;

/**
 * 逻辑路径重算结果（提交裁决与回显共用）
 *
 * @param reachedNos            到达题号（按到达顺序）
 * @param skippedNos            跳题跳过题号
 * @param hiddenNos             题目关联未命中隐藏题号
 * @param optionPoolByQuestion  运行时选项池（仅到达的选择型题 0/1/4）
 * @param effectiveFlags        题目ID → 有效状态
 * @param jumpEnded             是否命中跳题终态
 * @param effectiveVisibleNos   有效可见题号
 * @param effectiveRequiredNos  有效必答题号
 */
public record LogicPathResult(List<Integer> reachedNos, List<Integer> skippedNos, List<Integer> hiddenNos,
                              Map<Integer, List<String>> optionPoolByQuestion,
                              Map<Long, EffectiveFlags> effectiveFlags, boolean jumpEnded,
                              List<Integer> effectiveVisibleNos, List<Integer> effectiveRequiredNos) {
}
