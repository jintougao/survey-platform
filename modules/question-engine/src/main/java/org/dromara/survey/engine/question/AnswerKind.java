package org.dromara.survey.engine.question;

/**
 * 答案形态：由 handler 的 {@link QuestionMeta#answerKind()} 声明，决定答案落库列
 * <p>见《问卷题目架构设计》§2.6 / §5.1.1。</p>
 */
public enum AnswerKind {

    /**
     * 选项键（answer_options）
     */
    OPTIONS,

    /**
     * 文本（answer_text）
     */
    TEXT,

    /**
     * 评分值（rating_value）
     */
    RATING,

    /**
     * 结构化 JSON（answer_json）
     */
    JSON,

    /**
     * 附件引用（answer_json）
     */
    FILE
}
