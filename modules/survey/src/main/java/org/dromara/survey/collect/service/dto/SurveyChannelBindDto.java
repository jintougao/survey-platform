package org.dromara.survey.collect.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.collect.domain.SurveyChannelBind;

/**
 * survey_channel_bind DTO
 */
@Data
@AutoMapper(target = SurveyChannelBind.class)
public class SurveyChannelBindDto implements Serializable {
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
