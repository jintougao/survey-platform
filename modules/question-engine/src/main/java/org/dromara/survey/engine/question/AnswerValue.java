package org.dromara.survey.engine.question;

import java.math.BigDecimal;

/**
 * 答案值对象（题型 handler 的统一入参载体）
 *
 * @param options 选项键（单选/多选/下拉/评分选项量表等）
 * @param text    文本答案
 * @param rating  评分值
 * @param json    结构化 JSON 答案（多空/矩阵/级联/排序/文件等）
 */
public record AnswerValue(String options, String text, BigDecimal rating, String json) {
}
