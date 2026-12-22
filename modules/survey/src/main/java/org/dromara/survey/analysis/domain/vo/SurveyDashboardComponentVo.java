package org.dromara.survey.analysis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.analysis.domain.dto.SurveyDashboardComponentDto;

/**
 * SurveyDashboardComponent VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyDashboardComponentDto.class)
public class SurveyDashboardComponentVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private Long dashboardId;
    private Integer componentType;
    private String title;
    private String layoutJson;
    private Integer dataSourceType;
    private String dataBinding;
    private Integer sortOrder;
    private Integer status;
}
