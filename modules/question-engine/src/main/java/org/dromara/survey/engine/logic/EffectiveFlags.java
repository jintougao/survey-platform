package org.dromara.survey.engine.logic;

/**
 * 题目有效状态（规则求值与逻辑路径合成后）
 *
 * @param visible  有效可见
 * @param required 有效必答
 */
public record EffectiveFlags(boolean visible, boolean required) {
}
