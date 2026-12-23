package org.dromara.survey.operation.domain.dto;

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
    /** 工单信息 */
    private SurveyTicketDto ticket;
    /** 流转记录列表 */
    private List<SurveyTicketFlowDto> flows;
    /** 来源记录列表 */
    private List<SurveyTicketSourceDto> sources;
}
