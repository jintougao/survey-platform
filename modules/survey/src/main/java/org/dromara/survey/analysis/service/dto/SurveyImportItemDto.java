package org.dromara.survey.analysis.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import org.dromara.survey.analysis.domain.SurveyImportItem;

/**
 * survey_import_item DTO
 */
@Data
@AutoMapper(target = SurveyImportItem.class)
public class SurveyImportItemDto implements Serializable {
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
