package org.dromara.survey.engine.question;

import java.math.BigDecimal;

/**
 * 题目值对象（题型 handler 的统一入参载体）
 * <p>
 * 保留《问卷题目架构设计》§5.1.1 的字段约定；各题型私有契约（options_schema）的解析与校验由各 handler 自行负责。
 * </p>
 *
 * @param type          题型枚举值
 * @param options       选项 JSON（选择题选项；排序题候选项等）
 * @param optionsSchema 复杂题型契约 JSON（形状由各 handler 定义）
 * @param minValue      评分题最小值
 * @param maxValue      评分题最大值（满分）
 * @param textMaxLength 文本/填空最大长度
 * @param required      是否必答
 * @param ratingMode    评分题量表模式（仅题型2）：0数值量表 1选项量表
 */
public record QuestionPayload(Integer type, String options, String optionsSchema,
                              BigDecimal minValue, BigDecimal maxValue,
                              Integer textMaxLength, boolean required, Integer ratingMode) {

    /**
     * 兼容 v1.0 构造（ratingMode 缺省 0）
     */
    public QuestionPayload(Integer type, String options, String optionsSchema, BigDecimal minValue,
                           BigDecimal maxValue, Integer textMaxLength, boolean required) {
        this(type, options, optionsSchema, minValue, maxValue, textMaxLength, required, 0);
    }

    /**
     * 获取评分模式，未设置时默认 0（数值量表）
     */
    public int ratingModeOrDefault() {
        return ratingMode == null ? 0 : ratingMode;
    }
}
