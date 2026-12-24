package org.dromara.survey.survey.domain.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 审批数据统计 DTO
 */
@Data
public class ApprovalStatDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 待我处理数（当前登录用户可处理的待办审批任务数） */
    private Long myPendingCount;
    /** 我已处理数（当前登录用户已通过/已驳回的任务数） */
    private Long myHandledCount;
    /** 全部审批中数（全部审批实例中状态为审批中的数量） */
    private Long totalApprovingCount;
    /** 全部审批通过数（全部审批实例中状态为已通过的数量） */
    private Long totalApprovedCount;
}
