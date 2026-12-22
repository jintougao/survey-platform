package org.dromara.survey.operation.controller.web.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.operation.service.dto.SurveyTicketFlowDto;

/**
 * SurveyTicketFlow VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyTicketFlowDto.class)
public class SurveyTicketFlowVo implements Serializable {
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
