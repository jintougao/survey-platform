package org.dromara.survey.operation.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Data
public class TicketDetailVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 工单信息
     */
    private SurveyTicketVo ticket;
    /**
     * 流转记录列表
     */
    private List<SurveyTicketFlowVo> flows;
    /**
     * 来源记录列表
     */
    private List<SurveyTicketSourceVo> sources;
}
