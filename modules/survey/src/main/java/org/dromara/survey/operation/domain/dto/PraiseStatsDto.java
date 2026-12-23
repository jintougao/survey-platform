package org.dromara.survey.operation.domain.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 表扬统计 DTO
 */
@Data
public class PraiseStatsDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /** 表扬总数 */
    private Long totalCount;
    /** 本月表扬数 */
    private Long monthCount;
    /** 线上表扬数 */
    private Long onlineCount;
    /** 线下表扬数 */
    private Long offlineCount;
    /** 涉及科室数 */
    private Long deptCount;
    /** 科室排行列表 */
    private List<Map<String, Object>> deptRanking;
    /** 人员排行列表 */
    private List<Map<String, Object>> personRanking;
}
