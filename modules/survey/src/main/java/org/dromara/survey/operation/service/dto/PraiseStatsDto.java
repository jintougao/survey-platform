package org.dromara.survey.operation.service.dto;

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
    private Long totalCount;
    private Long monthCount;
    private Long onlineCount;
    private Long offlineCount;
    private Long deptCount;
    private List<Map<String, Object>> deptRanking;
    private List<Map<String, Object>> personRanking;
}
