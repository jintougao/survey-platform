package org.dromara.survey.engine.rule;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.dromara.common.core.exception.ServiceException;

import java.util.Arrays;

/**
 * 条件规则操作符白名单（见《问卷题目架构设计》§2.6 / §5.10）
 */
@Getter
@AllArgsConstructor
public enum RuleOp {

    EQ("eq"),
    NE("ne"),
    IN("in"),
    NOT_IN("notIn"),
    GT("gt"),
    GTE("gte"),
    LT("lt"),
    LTE("lte"),
    EMPTY("empty"),
    NOT_EMPTY("notEmpty");

    /**
     * 规则 JSON 中的操作符字面量
     */
    private final String code;

    /**
     * 按编码获取规则操作符枚举
     */
    public static RuleOp of(String code) {
        return Arrays.stream(values())
            .filter(op -> op.code.equals(code))
            .findFirst()
            .orElseThrow(() -> new ServiceException("不支持的规则操作符: " + code));
    }
}
