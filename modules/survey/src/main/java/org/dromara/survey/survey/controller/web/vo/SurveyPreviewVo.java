package org.dromara.survey.survey.controller.web.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 版本只读预览 VO
 */
@Data
public class SurveyPreviewVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private SurveyVersionVo version;
    private List<VersionQuestionVo> questions;
    private List<LogicRuleVo> logicRules;
}
