package org.dromara.survey.collect.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.collect.domain.SurveyContactField;

/**
 * survey_contact_field DTO
 */
@Data
@AutoMapper(target = SurveyContactField.class)
public class SurveyContactFieldDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private String fieldName;
    private Integer fieldType;
    private String options;
    private Integer required;
    private Integer status;
    private Integer sortOrder;
}
