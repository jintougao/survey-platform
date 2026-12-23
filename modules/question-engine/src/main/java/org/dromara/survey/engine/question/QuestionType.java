package org.dromara.survey.engine.question;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.dromara.common.core.exception.ServiceException;

import java.util.Arrays;

/**
 * 题型枚举（0~10）
 * <p>见《问卷题目架构设计》§2.6 / §5.1；新增题型只允许在末尾追加，禁止复用旧值。</p>
 */
@Getter
@AllArgsConstructor
public enum QuestionType {

    SINGLE_CHOICE(0, "单选"),
    MULTI_CHOICE(1, "多选"),
    RATING(2, "评分"),
    LONG_TEXT(3, "长文本"),
    DROPDOWN(4, "下拉"),
    SHORT_TEXT(5, "短文本"),
    MULTI_BLANK(6, "多空填空"),
    MATRIX(7, "矩阵"),
    CASCADE(8, "级联"),
    RANKING(9, "排序"),
    FILE(10, "文件上传");

    /**
     * 题型枚举值
     */
    private final int code;

    /**
     * 题型中文名
     */
    private final String label;

    /**
     * 按编码获取题型枚举
     */
    public static QuestionType of(int code) {
        return Arrays.stream(values())
            .filter(type -> type.code == code)
            .findFirst()
            .orElseThrow(() -> new ServiceException("不支持的题型: " + code));
    }
}
