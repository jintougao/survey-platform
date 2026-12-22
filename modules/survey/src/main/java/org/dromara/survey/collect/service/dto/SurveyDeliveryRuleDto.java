package org.dromara.survey.collect.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.collect.domain.SurveyDeliveryRule;

/**
 * survey_delivery_rule DTO
 */
@Data
@AutoMapper(target = SurveyDeliveryRule.class)
public class SurveyDeliveryRuleDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private Long surveyId;
    private Long versionId;
    private String ruleName;
    private String triggerEvent;
    private String triggerCondition;
    private String channelOrder;
    private Integer delayHours;
    private Integer dedupIntervalDays;
    private Integer enabled;
}
