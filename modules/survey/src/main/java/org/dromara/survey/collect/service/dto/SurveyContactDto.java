package org.dromara.survey.collect.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.collect.domain.SurveyContact;

/**
 * survey_contact DTO
 */
@Data
@AutoMapper(target = SurveyContact.class)
public class SurveyContactDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private String name;
    private String phone;
    private Long groupId;
    private Integer source;
    private Long patientId;
    private String customFields;
    private String remark;
    private Integer status;
}
