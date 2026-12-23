package org.dromara.survey.survey.domain.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.dromara.common.core.exception.ServiceException;

import java.util.Arrays;

/**
 * 问卷状态（survey_info.status），见《问卷题目架构设计》§2.6
 */
@Getter
@AllArgsConstructor
public enum SurveyStatusEnum {

    DRAFT(0, "草稿"),
    PENDING_APPROVAL(1, "待审批"),
    PUBLISHED(2, "已发布"),
    OFFLINE(3, "已下线"),
    DELETED(9, "已删除");

    /** 编码 */
    private final Integer code;
    /** 中文名称 */
    private final String label;

    /**
     * 按编码获取问卷状态枚举
     */
    public static SurveyStatusEnum of(Integer code) {
        return Arrays.stream(values())
            .filter(item -> item.code.equals(code))
            .findFirst()
            .orElseThrow(() -> new ServiceException("非法的问卷状态: " + code));
    }

    /**
     * 按编码获取问卷状态中文文案
     */
    public static String labelOf(Integer code) {
        return Arrays.stream(values())
            .filter(item -> item.code.equals(code))
            .map(SurveyStatusEnum::getLabel)
            .findFirst()
            .orElse("");
    }
}
