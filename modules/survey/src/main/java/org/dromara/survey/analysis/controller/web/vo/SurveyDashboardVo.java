package org.dromara.survey.analysis.controller.web.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.analysis.service.dto.SurveyDashboardDto;

/**
 * SurveyDashboard VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyDashboardDto.class)
public class SurveyDashboardVo implements Serializable {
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
