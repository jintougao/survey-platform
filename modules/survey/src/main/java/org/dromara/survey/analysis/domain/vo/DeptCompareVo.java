package org.dromara.survey.analysis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.survey.analysis.domain.dto.DeptCompareDto;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 科室对比 VO（出参）
 */
@Data
@AutoMapper(target = DeptCompareDto.class)
public class DeptCompareVo implements Serializable {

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
