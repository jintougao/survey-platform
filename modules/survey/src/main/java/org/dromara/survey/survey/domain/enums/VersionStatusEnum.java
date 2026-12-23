package org.dromara.survey.survey.domain.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 问卷版本状态（survey_version.status），见《问卷题目架构设计》§2.6
 */
@Getter
@AllArgsConstructor
public enum VersionStatusEnum {

    DRAFT(0, "草稿"),
    PENDING_APPROVAL(1, "待审批"),
    ACTIVE(2, "生效"),
    REJECTED(3, "已驳回"),
    SUPERSEDED(4, "已被替代"),
    OFFLINE(5, "已下线"),
    DELETED(9, "已删除");

    /** 编码 */
    private final Integer code;
    /** 中文名称 */
    private final String label;

    /**
     * 按编码获取版本状态中文文案
     */
    public static String labelOf(Integer code) {
        return Arrays.stream(values())
            .filter(item -> item.code.equals(code))
            .map(VersionStatusEnum::getLabel)
            .findFirst()
            .orElse("");
    }
}
