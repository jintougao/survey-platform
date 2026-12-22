package org.dromara.survey.analysis.controller.web.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.analysis.service.dto.SurveyJourneyNodeDto;

/**
 * SurveyJourneyNode VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyJourneyNodeDto.class)
public class SurveyJourneyNodeVo implements Serializable {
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
