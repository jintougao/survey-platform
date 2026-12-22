package org.dromara.survey.collect.controller.web.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.collect.service.dto.SurveyContactFieldDto;

/**
 * SurveyContactField VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyContactFieldDto.class)
public class SurveyContactFieldVo implements Serializable {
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
