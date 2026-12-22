package org.dromara.survey.operation.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.operation.domain.dto.SurveyTicketTriggerRuleDto;

/**
 * SurveyTicketTriggerRule VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyTicketTriggerRuleDto.class)
public class SurveyTicketTriggerRuleVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private String ruleCode;
    private String ruleName;
    private Integer triggerSource;
    private String conditionJson;
    private Integer actionMode;
    private Integer ticketType;
    private Integer priority;
    private Integer dueDays;
    private Integer respDeptStrategy;
    private Long respDeptId;
    private Integer enabled;
}
