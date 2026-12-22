package org.dromara.survey.analysis.controller.web.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import org.dromara.survey.analysis.service.dto.SurveyImportItemDto;

/**
 * SurveyImportItem VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyImportItemDto.class)
public class SurveyImportItemVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private Long batchId;
    private Integer questionNo;
    private String questionTitle;
    private Integer sampleCount;
    private BigDecimal satisfyRate;
    private BigDecimal dissatisfyRate;
}
