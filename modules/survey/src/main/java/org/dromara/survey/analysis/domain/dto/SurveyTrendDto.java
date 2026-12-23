package org.dromara.survey.analysis.domain.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 趋势项 DTO
 */
@Data
public class SurveyTrendDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /** 统计期间（如 2026-11 / 2026Q4 / 2026） */
    private String period;
    /** 答卷数 */
    private Long count;
    /** 有效答卷数 */
    private Long validCount;
    /** 平均满意度评分 */
    private BigDecimal avgSatisfaction;
}
