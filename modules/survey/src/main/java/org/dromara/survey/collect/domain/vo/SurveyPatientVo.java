package org.dromara.survey.collect.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.collect.domain.dto.SurveyPatientDto;

/**
 * SurveyPatient VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyPatientDto.class)
public class SurveyPatientVo implements Serializable {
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
