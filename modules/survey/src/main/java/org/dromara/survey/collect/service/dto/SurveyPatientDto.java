package org.dromara.survey.collect.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.collect.domain.SurveyPatient;

/**
 * survey_patient DTO
 */
@Data
@AutoMapper(target = SurveyPatient.class)
public class SurveyPatientDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private String patientNo;
    private String nameMasked;
    private String phoneMasked;
    private String phoneHash;
    private Long userId;
    private String mergeKey;
    private Integer source;
    private Integer answerCount;
    private Date lastAnswerTime;
}
