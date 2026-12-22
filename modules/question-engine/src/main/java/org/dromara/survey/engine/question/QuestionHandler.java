package org.dromara.survey.engine.question;

import java.util.List;

/**
 * 题型处理器 SPI（11 类基线题型 + 扩展题型各一个 Spring Bean 实现）
 * <p>见《问卷题目架构设计》§5.1.1 / ADR-13。</p>
 */
public interface QuestionHandler {

    /**
     * 题型枚举值
     */
    int type();

    /**
     * 题型元信息
     */
    QuestionMeta meta();

    /**
     * 保存题目时的定义校验
     */
    void validateDefinition(QuestionPayload payload);

    /**
     * 提交答卷时的答案校验
     */
    void validateAnswer(QuestionPayload payload, AnswerValue answer);

    /**
     * 统计
     */
    QuestionStatVo stat(QuestionPayload payload, List<AnswerValue> answers);

    /**
     * 回显
     */
    AnswerRenderVo render(QuestionPayload payload, AnswerValue answer, RenderContext ctx);
}
