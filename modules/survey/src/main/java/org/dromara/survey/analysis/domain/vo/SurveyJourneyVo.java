package org.dromara.survey.analysis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.analysis.domain.dto.SurveyJourneyDto;

/**
 * SurveyJourney VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyJourneyDto.class)
public class SurveyJourneyVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private String flowName;
    private Long ownerId;
    private String adminIds;
    private String memberIds;
    private Integer status;
}
