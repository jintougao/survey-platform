package org.dromara.survey.operation.service.dto;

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
    private String opinion;
    private String attachments;
    private String requirement;
}
