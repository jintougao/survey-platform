package org.dromara.survey.analysis.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.analysis.domain.SurveyJourneyNode;

/**
 * survey_journey_node DTO
 */
@Data
@AutoMapper(target = SurveyJourneyNode.class)
public class SurveyJourneyNodeDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private Long journeyId;
    private String stageName;
    private Integer stageOrder;
    private String nodeName;
    private Integer nodeOrder;
    private String sceneDesc;
    private String painPoint;
    private String opportunity;
    private String userExpect;
    private String formulaExpr;
    private String formulaItems;
    private Integer enabled;
}
