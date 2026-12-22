package org.dromara.survey.collect.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.collect.domain.dto.SurveyContactGroupDto;

/**
 * SurveyContactGroup VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyContactGroupDto.class)
public class SurveyContactGroupVo implements Serializable {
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
