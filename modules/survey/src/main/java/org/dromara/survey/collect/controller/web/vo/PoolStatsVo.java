package org.dromara.survey.collect.controller.web.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 回收池统计 VO
 */
@Data
public class PoolStatsVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long surveyId;
    private Long anonymousCount;
    private Long realNameCount;
    private Long totalCount;
}
