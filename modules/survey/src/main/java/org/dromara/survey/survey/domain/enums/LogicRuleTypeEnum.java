package org.dromara.survey.survey.domain.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.dromara.common.core.exception.ServiceException;

import java.util.Arrays;

/**
 * 逻辑规则类型（survey_logic_rule.rule_type）
 */
@Getter
@AllArgsConstructor
public enum LogicRuleTypeEnum {

    JUMP(1, "跳题"),
    OPTION_RELATION(2, "选项关联"),
    QUESTION_RELATION(3, "题目关联");

    /** 编码 */
    private final Integer code;
    /** 中文名称 */
    private final String label;

    /**
     * 按编码获取逻辑规则类型枚举
     */
    public static LogicRuleTypeEnum of(Integer code) {
        return Arrays.stream(values())
            .filter(item -> item.code.equals(code))
            .findFirst()
            .orElseThrow(() -> new ServiceException("非法的逻辑规则类型: " + code));
    }
}
