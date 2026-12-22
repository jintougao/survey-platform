package org.dromara.survey.analysis.service.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 多维统计核心指标 DTO
 */
@Data
public class MultiDimOverviewDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long totalCount;
    private Long validCount;
    private BigDecimal validRate;
    private BigDecimal avgSatisfaction;
    private BigDecimal avgDurationSeconds;
    private Long pendingTicketCount;
    private Long surveyCount;
}
