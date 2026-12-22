package org.dromara.survey.engine.question;

import com.fasterxml.jackson.databind.JsonNode;

import java.math.BigDecimal;

/**
 * 选项视图（题型 handler 内部解析 options JSON 后的结构）
 *
 * @param key         选项键
 * @param label       选项文案（源语言）
 * @param score       分值（评分选项量表/矩阵列，可空）
 * @param visibleRule 选项级参数过滤规则（仅允许 param.*，可空）
 */
public record OptionItem(String key, String label, BigDecimal score, JsonNode visibleRule) {
}
