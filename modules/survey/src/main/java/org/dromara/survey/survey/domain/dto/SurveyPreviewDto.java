package org.dromara.survey.survey.domain.dto;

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

    /**
     * 问卷基本信息
     */
    private SurveyDto survey;
    /**
     * 版本信息
     */
    private SurveyVersionDto version;
    /**
     * 题目列表
     */
    private List<VersionQuestionDto> questions;
    /**
     * 逻辑规则列表
     */
    private List<LogicRuleDto> logicRules;
    /**
     * 版本全部翻译（统一视图 bizType 1..8）
     */
    private List<SurveyTextDto> texts;
    /**
     * 版本统计信息（题目总数/必填题数/题型数/逻辑规则数/启用语言种数）
     */
    private SurveyDetailStatisticsDto statistics;
}
