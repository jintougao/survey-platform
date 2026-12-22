package org.dromara.survey.collect.controller.web.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

@Data
public class AnswerMetricsVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long surveyId;
    private Integer target;
    private Long totalCount;
    private Long validCount;
    private Long pendingCount;
    private BigDecimal completionRate;
    private BigDecimal validRate;
    private BigDecimal avgDurationSeconds;
}
