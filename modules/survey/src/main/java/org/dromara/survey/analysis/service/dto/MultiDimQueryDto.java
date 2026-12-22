package org.dromara.survey.analysis.service.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 多维统计查询 DTO
 */
@Data
public class MultiDimQueryDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private List<Long> surveyIds;
    private Long surveyId;
    private Long deptId;
    private Integer visitType;
    private Date startTime;
    private Date endTime;
    /** 交叉/对比维度：dept / visitType / question */
    private String dimension;
    private Long questionId;
}
