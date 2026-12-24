package org.dromara.survey.survey.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 问卷版本详情统计信息 VO
 */
@Data
public class SurveyDetailStatisticsVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 题目总数（版本未删除题目数，含停用题）
     */
    private Integer questionCount;
    /**
     * 必填题数
     */
    private Integer requiredQuestionCount;
    /**
     * 题型数（去重）
     */
    private Integer questionTypeCount;
    /**
     * 逻辑规则数
     */
    private Integer logicRuleCount;
    /**
     * 启用语言种数
     */
    private Integer enabledLanguageCount;
}
