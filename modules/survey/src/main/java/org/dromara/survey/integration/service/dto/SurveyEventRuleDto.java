package org.dromara.survey.integration.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.integration.domain.SurveyEventRule;

/**
 * survey_event_rule DTO
 */
@Data
@AutoMapper(target = SurveyEventRule.class)
public class SurveyEventRuleDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private String ruleName;
    private String eventCode;
    private String sourceSystem;
    private Integer actionType;
    private Long targetId;
    private String conditionJson;
    private Integer enabled;
}
