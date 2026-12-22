package org.dromara.survey.analysis.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.analysis.domain.SurveyDashboard;

/**
 * survey_dashboard DTO
 */
@Data
@AutoMapper(target = SurveyDashboard.class)
public class SurveyDashboardDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private String boardName;
    private Integer status;
    private String visibleRoles;
    private Integer shareMode;
    private String sharePasswordHash;
    private String shareToken;
    private Date shareExpireTime;
    private Integer shareScope;
    private Integer externalEnabled;
}
