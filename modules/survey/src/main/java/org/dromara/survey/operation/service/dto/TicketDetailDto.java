package org.dromara.survey.operation.service.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 工单详情 DTO
 */
@Data
public class TicketDetailDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private SurveyTicketDto ticket;
    private List<SurveyTicketFlowDto> flows;
    private List<SurveyTicketSourceDto> sources;
}
