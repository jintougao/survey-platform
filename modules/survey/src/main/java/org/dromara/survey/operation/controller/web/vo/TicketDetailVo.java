package org.dromara.survey.operation.controller.web.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Data
public class TicketDetailVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private SurveyTicketVo ticket;
    private List<SurveyTicketFlowVo> flows;
    private List<SurveyTicketSourceVo> sources;
}
