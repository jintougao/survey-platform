package org.dromara.survey.analysis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.survey.analysis.domain.dto.SurveyStatDto;
import org.dromara.survey.engine.question.QuestionStatVo;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 问卷统计 VO（出参，按题型 handler.stat 汇总）
 */
@Data
@AutoMapper(target = SurveyStatDto.class)
public class SurveyStatVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 问卷ID */
    private Long surveyId;
    /** 版本ID */
    private Long versionId;
    /** 版本号 */
    private Integer versionNo;
    /** 累计答卷数 */
    private Long totalCount;
    /** 有效答卷数 */
    private Long validCount;
    /** 平均满意度评分 */
    private BigDecimal avgSatisfaction;
    /** 平均作答时长（秒） */
    private BigDecimal avgDurationSeconds;
    /** 题目统计列表（按题型汇总） */
    private List<QuestionStatVo> questions;
}
