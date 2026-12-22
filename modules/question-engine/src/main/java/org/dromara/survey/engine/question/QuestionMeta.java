package org.dromara.survey.engine.question;

/**
 * 题型元信息（题型引擎对外契约，前端组件注册依据）
 *
 * @param type        题型枚举值
 * @param code        题型英文编码（如 SINGLE_CHOICE）
 * @param label       题型中文名
 * @param answerKind  答案形态（决定落库列）
 * @param localizable 是否存在可本地化文案
 */
public record QuestionMeta(int type, String code, String label, AnswerKind answerKind, boolean localizable) {
}
