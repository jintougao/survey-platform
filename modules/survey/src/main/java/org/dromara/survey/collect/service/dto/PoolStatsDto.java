package org.dromara.survey.collect.service.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 回收池统计 DTO
 */
@Data
public class PoolStatsDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long surveyId;
    private Long anonymousCount;
    private Long realNameCount;
    private Long totalCount;
}
