package org.dromara.survey.collect.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.collect.domain.SurveyContactGroup;

/**
 * survey_contact_group DTO
 */
@Data
@AutoMapper(target = SurveyContactGroup.class)
public class SurveyContactGroupDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private String groupName;
    private Long parentId;
    private String ancestors;
    private Long deptId;
    private Integer sortOrder;
    private Integer status;
}
