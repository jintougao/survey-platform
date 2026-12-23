package org.dromara.survey.survey.domain.vo;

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

    /**
     * 版本信息
     */
    private SurveyVersionVo version;
    /**
     * 题目列表
     */
    private List<VersionQuestionVo> questions;
    /**
     * 逻辑规则列表
     */
    private List<LogicRuleVo> logicRules;
}
