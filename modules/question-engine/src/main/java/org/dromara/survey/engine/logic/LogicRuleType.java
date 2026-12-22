package org.dromara.survey.engine.logic;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 显式逻辑规则类型（见《问卷题目架构设计》§2.6 / §5.16）
 */
@Getter
@AllArgsConstructor
public enum LogicRuleType {

    /**
     * 跳题（按选项跳到目标题 / 直接结束问卷）
     */
    JUMP(1, "跳题"),

    /**
     * 选项关联（目标题选项池来自源题已选选项）
     */
    OPTION_LINK(2, "选项关联"),

    /**
     * 题目关联（目标题显隐取决于源题是否选中指定选项）
     */
    QUESTION_LINK(3, "题目关联");

    private final int code;
    private final String label;
}
