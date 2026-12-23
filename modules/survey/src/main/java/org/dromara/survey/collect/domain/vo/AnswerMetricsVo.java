package org.dromara.survey.collect.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

@Data
public class AnswerMetricsVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 问卷ID
     */
    private Long surveyId;
    /**
     * 目标答卷数（为空或 0 表示不设目标）
     */
    private Integer target;
    /**
     * 累计答卷数
     */
    private Long totalCount;
    /**
     * 有效答卷数
     */
    private Long validCount;
    /**
     * 待处理（未判定有效性）答卷数
     */
    private Long pendingCount;
    /**
     * 完成率（累计答卷数/目标答卷数）
     */
    private BigDecimal completionRate;
    /**
     * 有效率（有效答卷数/累计答卷数）
     */
    private BigDecimal validRate;
    /**
     * 平均作答时长（秒）
     */
    private BigDecimal avgDurationSeconds;
}
