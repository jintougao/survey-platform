package org.dromara.survey.survey.domain.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.dromara.common.core.exception.ServiceException;

import java.util.Arrays;

/**
 * 语言类型枚举（SurveyLangEnum，仅允许末尾追加，禁止复用旧值）
 * <p>见《问卷题目架构设计》§2.6 / §3.5.3。</p>
 */
@Getter
@AllArgsConstructor
public enum SurveyLangEnum {

    ZH_CN(0, "简体中文"),
    ZH_TW(1, "繁体中文"),
    EN(2, "英文"),
    KO(3, "韩文"),
    JA(4, "日文");

    /** 编码 */
    private final Integer code;
    /** 中文名称 */
    private final String label;

    /**
     * 按编码获取语言枚举
     */
    public static SurveyLangEnum of(Integer code) {
        if (code == null) {
            throw new ServiceException("语言配置非法：语言不能为空");
        }
        return Arrays.stream(values())
            .filter(item -> item.code.equals(code))
            .findFirst()
            .orElseThrow(() -> new ServiceException("不支持的语言码: " + code));
    }

    /**
     * 判断语言编码是否合法
     */
    public static boolean isValid(Integer code) {
        return code != null && Arrays.stream(values()).anyMatch(item -> item.code.equals(code));
    }
}
