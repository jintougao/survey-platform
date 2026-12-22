package org.dromara.survey.operation.controller.web.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

@Data
public class TicketActionVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private String opinion;
    private String attachments;
    private String requirement;
}
