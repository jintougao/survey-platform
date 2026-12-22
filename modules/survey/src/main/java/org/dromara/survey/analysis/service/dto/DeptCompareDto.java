package org.dromara.survey.analysis.service.dto;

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
    private Long deptId;
    private String deptName;
    private Long count;
    private BigDecimal avgSatisfaction;
    private BigDecimal diffFromHospital;
    private Integer rank;
}
