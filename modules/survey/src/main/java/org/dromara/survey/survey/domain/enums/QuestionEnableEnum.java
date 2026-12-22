package org.dromara.survey.survey.domain.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 通用启用状态 enable：0启用 1停用 9删除
 * <p>注意与业务开关（1=开启）语义区分，见《问卷题目架构设计》§2.6 语义提醒。</p>
 */
@Getter
@AllArgsConstructor
public enum QuestionEnableEnum {

    ENABLED(0, "启用"),
    DISABLED(1, "停用"),
    DELETED(9, "已删除");

    private final Integer code;
    private final String label;
}
