package org.dromara.survey.analysis.service.dto;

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
    private String period;
    private Long count;
    private Long validCount;
    private BigDecimal avgSatisfaction;
}
