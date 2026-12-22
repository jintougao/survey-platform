package org.dromara.survey.operation.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.operation.domain.SurveyTicketSource;

/**
 * survey_ticket_source DTO
 */
@Data
@AutoMapper(target = SurveyTicketSource.class)
public class SurveyTicketSourceDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private Long ticketId;
    private Integer sourceType;
    private Long sourceRefId;
    private String sourceDesc;
    private String triggerRuleCode;
    private String dedupKey;
    private Integer merged;
    private Date createTime;
}
