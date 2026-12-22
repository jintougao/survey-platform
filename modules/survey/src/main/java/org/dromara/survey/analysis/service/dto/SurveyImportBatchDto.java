package org.dromara.survey.analysis.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.analysis.domain.SurveyImportBatch;

/**
 * survey_import_batch DTO
 */
@Data
@AutoMapper(target = SurveyImportBatch.class)
public class SurveyImportBatchDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private Integer sourceType;
    private Integer periodType;
    private String dataPeriod;
    private String batchNo;
    private Integer itemCount;
    private Integer sampleCount;
    private String fileName;
    private Integer status;
    private Long importedBy;
    private Date importTime;
    private String remarks;
}
