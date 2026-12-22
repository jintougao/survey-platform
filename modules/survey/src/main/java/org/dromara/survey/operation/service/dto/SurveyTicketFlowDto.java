package org.dromara.survey.operation.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.operation.domain.SurveyTicketFlow;

/**
 * survey_ticket_flow DTO
 */
@Data
@AutoMapper(target = SurveyTicketFlow.class)
public class SurveyTicketFlowDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private Long ticketId;
    private Integer levelNo;
    private String action;
    private Long actorId;
    private String actorName;
    private String actorRole;
    private String opinion;
    private String attachments;
    private Date createTime;
}
