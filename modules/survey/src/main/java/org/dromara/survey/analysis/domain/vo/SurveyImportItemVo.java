package org.dromara.survey.analysis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import org.dromara.survey.analysis.domain.dto.SurveyImportItemDto;

/**
 * SurveyImportItem VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyImportItemDto.class)
public class SurveyImportItemVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 主键ID
     */
    private Long id;
    /**
     * 导入批次 id
     */
    private Long batchId;
    /**
     * 题目序号
     */
    private Integer questionNo;
    /**
     * 题目标题
     */
    private String questionTitle;
    /**
     * 样本量
     */
    private Integer sampleCount;
    /**
     * 满意率
     */
    private BigDecimal satisfyRate;
    /**
     * 不满意率
     */
    private BigDecimal dissatisfyRate;
}
