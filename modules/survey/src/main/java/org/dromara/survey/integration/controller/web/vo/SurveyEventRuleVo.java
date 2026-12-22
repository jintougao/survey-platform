package org.dromara.survey.integration.controller.web.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.integration.service.dto.SurveyEventRuleDto;

/**
 * SurveyEventRule VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyEventRuleDto.class)
public class SurveyEventRuleVo implements Serializable {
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
