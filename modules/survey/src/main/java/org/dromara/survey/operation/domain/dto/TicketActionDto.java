package org.dromara.survey.operation.domain.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 工单动作 DTO（开始/提交/审批/驳回/已阅）
 */
@Data
public class TicketActionDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /** 处理意见 */
    private String opinion;
    /** 附件列表（JSON） */
    private String attachments;
    /** 整改要求 */
    private String requirement;
}
