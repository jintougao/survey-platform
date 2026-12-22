package org.dromara.survey.analysis.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.analysis.domain.SurveyJourney;

/**
 * survey_journey DTO
 */
@Data
@AutoMapper(target = SurveyJourney.class)
public class SurveyJourneyDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private String flowName;
    private Long ownerId;
    private String adminIds;
    private String memberIds;
    private Integer status;
}
