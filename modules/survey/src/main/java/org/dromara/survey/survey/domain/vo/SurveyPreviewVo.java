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
     * 问卷基本信息
     */
    private SurveyVo survey;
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
    /**
     * 版本全部翻译
     */
    private List<SurveyTextVo> texts;
    /**
     * 版本统计信息（题目总数/必填题数/题型数/逻辑规则数/启用语言种数）
     */
    private SurveyDetailStatisticsVo statistics;
}
