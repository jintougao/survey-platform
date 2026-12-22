package org.dromara.survey.analysis.controller.web.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.analysis.service.dto.SurveyImportBatchDto;

/**
 * SurveyImportBatch VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyImportBatchDto.class)
public class SurveyImportBatchVo implements Serializable {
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
