package org.dromara.survey.collect.domain.vo;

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
    /**
     * 问卷ID
     */
    private Long surveyId;
    /**
     * 匿名池答卷数
     */
    private Long anonymousCount;
    /**
     * 实名池答卷数
     */
    private Long realNameCount;
    /**
     * 答卷总数
     */
    private Long totalCount;
}
