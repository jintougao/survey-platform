package org.dromara.survey.analysis.domain.dto;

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
    /** 累计答卷数 */
    private Long totalCount;
    /** 有效答卷数 */
    private Long validCount;
    /** 有效率（有效答卷数/累计答卷数） */
    private BigDecimal validRate;
    /** 平均满意度评分 */
    private BigDecimal avgSatisfaction;
    /** 平均作答时长（秒） */
    private BigDecimal avgDurationSeconds;
    /** 待处理工单数 */
    private Long pendingTicketCount;
    /** 纳入统计的问卷数 */
    private Long surveyCount;
}
