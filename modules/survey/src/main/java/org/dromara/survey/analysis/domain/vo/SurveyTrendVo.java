package org.dromara.survey.analysis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.survey.analysis.domain.dto.SurveyTrendDto;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 趋势项 VO（出参）
 */
@Data
@AutoMapper(target = SurveyTrendDto.class)
public class SurveyTrendVo implements Serializable {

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
