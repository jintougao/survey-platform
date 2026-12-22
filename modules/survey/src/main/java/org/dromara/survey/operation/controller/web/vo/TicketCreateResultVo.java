package org.dromara.survey.operation.controller.web.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 工单创建结果 VO（出参：{ticketId, existing, closed}）
 */
@Data
public class TicketCreateResultVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long ticketId;
    private Boolean existing;
    private Boolean closed;
}
