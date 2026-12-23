package org.dromara.survey.survey.domain.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.dromara.common.core.exception.ServiceException;

import java.util.Arrays;

/**
 * 题目库译文字段枚举（survey_question_text.field）
 * <p>见《问卷题目架构设计》§2.6 / §3.5.3。</p>
 */
@Getter
@AllArgsConstructor
public enum QuestionTextField {

    QUESTION_TITLE("question_title", "题目标题"),
    QUESTION_TEXT("question_text", "题干"),
    FILL_HINT("fill_hint", "填写提示"),
    LABEL("label", "选项文案"),
    SCHEMA_LABEL("schema_label", "题型契约内文案");

    /** 编码 */
    private final String code;
    /** 中文名称 */
    private final String label;

    /**
     * 按编码获取题目译文字段枚举
     */
    public static QuestionTextField of(String code) {
        if (code == null || code.isBlank()) {
            throw new ServiceException("翻译字段不能为空");
        }
        return Arrays.stream(values())
            .filter(item -> item.code.equals(code))
            .findFirst()
            .orElseThrow(() -> new ServiceException("翻译字段非法: " + code));
    }

    /**
     * 判断译文字段编码是否合法
     */
    public static boolean isValid(String code) {
        return code != null && Arrays.stream(values()).anyMatch(item -> item.code.equals(code));
    }
}
