package org.dromara.survey.survey.service.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 版本只读预览 DTO
 */
@Data
public class SurveyPreviewDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private SurveyVersionDto version;
    private List<VersionQuestionDto> questions;
    private List<LogicRuleDto> logicRules;
}
