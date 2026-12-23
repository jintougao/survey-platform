package org.dromara.survey.analysis.domain.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.analysis.domain.SurveyJourney;

/**
 * survey_journey DTO
 */
@Data
@AutoMapper(target = SurveyJourney.class)
public class SurveyJourneyDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /** 主键ID */
    private Long id;
    /** 流程名称 */
    private String flowName;
    /** 负责人 id */
    private Long ownerId;
    /** 管理员 id 列表（JSON） */
    private String adminIds;
    /** 成员 id 列表（JSON） */
    private String memberIds;
    /** 状态（0 正常 1 停用） */
    private Integer status;
}
