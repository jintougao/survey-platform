package org.dromara.survey.operation.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.operation.domain.SurveyPraise;

/**
 * survey_praise DTO
 */
@Data
@AutoMapper(target = SurveyPraise.class)
public class SurveyPraiseDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private Integer praiseType;
    private Integer source;
    private String sourceDetail;
    private Long targetDeptId;
    private String targetDeptName;
    private String targetPerson;
    private Long targetPersonId;
    private Date occurTime;
    private String content;
    private String attachments;
    private Integer aiExtracted;
}
