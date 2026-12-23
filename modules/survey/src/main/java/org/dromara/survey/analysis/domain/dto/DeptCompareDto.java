package org.dromara.survey.analysis.domain.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 科室对比 DTO
 */
@Data
public class DeptCompareDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /** 科室ID */
    private Long deptId;
    /** 科室名称 */
    private String deptName;
    /** 答卷数 */
    private Long count;
    /** 平均满意度评分 */
    private BigDecimal avgSatisfaction;
    /** 与全院平均分差值 */
    private BigDecimal diffFromHospital;
    /** 科室排名 */
    private Integer rank;
}
