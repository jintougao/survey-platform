package org.dromara.survey.survey.domain.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 审批列表"当前审批状态"枚举（等同于问卷版本当前审批状态，而不是单个审批任务节点状态）
 */
@Getter
@AllArgsConstructor
public enum ApprovalCurrentStatusEnum {

    DEPT_APPROVAL(1, "科室审批"),
    HOSPITAL_APPROVAL(2, "院级审批"),
    APPROVED(3, "审批通过"),
    REJECTED(4, "审批驳回");

    /** 编码 */
    private final Integer code;
    /** 中文名称 */
    private final String label;

    /**
     * 按最新审批实例状态与当前层级解析版本当前审批状态
     * <p>审批中：按 currentLevel 区分科室审批 / 院级审批；已通过 -> 审批通过；已驳回 -> 审批驳回；已撤销返回 null。</p>
     */
    public static ApprovalCurrentStatusEnum resolve(Integer approvalStatus, Integer currentLevel) {
        if (approvalStatus == null) {
            return null;
        }
        return switch (approvalStatus) {
            case 0 -> currentLevel != null && currentLevel >= 2 ? HOSPITAL_APPROVAL : DEPT_APPROVAL;
            case 1 -> APPROVED;
            case 2 -> REJECTED;
            default -> null;
        };
    }

    /**
     * 按编码获取当前审批状态中文文案
     */
    public static String labelOf(Integer code) {
        return Arrays.stream(values())
            .filter(item -> item.code.equals(code))
            .map(ApprovalCurrentStatusEnum::getLabel)
            .findFirst()
            .orElse("");
    }
}
