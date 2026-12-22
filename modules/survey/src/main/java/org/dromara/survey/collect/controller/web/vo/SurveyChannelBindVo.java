package org.dromara.survey.collect.controller.web.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.collect.service.dto.SurveyChannelBindDto;

/**
 * SurveyChannelBind VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyChannelBindDto.class)
public class SurveyChannelBindVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private String channelCode;
    private Long surveyId;
    private Long versionId;
    private String carryForm;
    private String embedConfig;
    private Integer status;
    private Integer sortOrder;
}
