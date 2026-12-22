package org.dromara.survey.survey.controller.web.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.survey.service.dto.SurveyTemplateDto;

/**
 * SurveyTemplate VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyTemplateDto.class)
public class SurveyTemplateVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private String name;
    private String category;
    private String tags;
    private String description;
    private Integer questionCount;
    private Long deptId;
    private String deptName;
    private Integer isPublic;
    private Integer status;
    private Long activeVersionId;
    private Integer activeVersionNo;
    private Integer latestVersionNo;
    private Integer sortOrder;
}
