package org.dromara.survey.collect.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.collect.domain.dto.SurveyDeliveryRuleDto;

/**
 * SurveyDeliveryRule VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyDeliveryRuleDto.class)
public class SurveyDeliveryRuleVo implements Serializable {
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
