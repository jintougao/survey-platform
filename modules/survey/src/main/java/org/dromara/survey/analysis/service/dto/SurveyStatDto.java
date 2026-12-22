package org.dromara.survey.analysis.service.dto;

import lombok.Data;
import org.dromara.survey.engine.question.QuestionStatVo;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 问卷统计 DTO（按题型 handler.stat 汇总）
 */
@Data
public class SurveyStatDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long surveyId;
    private Long versionId;
    private Integer versionNo;
    private Long totalCount;
    private Long validCount;
    private BigDecimal avgSatisfaction;
    private BigDecimal avgDurationSeconds;
    private List<QuestionStatVo> questions;
}
