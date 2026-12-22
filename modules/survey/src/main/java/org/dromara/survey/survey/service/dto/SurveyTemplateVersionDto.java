package org.dromara.survey.survey.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.survey.domain.SurveyTemplateVersion;

/**
 * survey_template_version DTO
 */
@Data
@AutoMapper(target = SurveyTemplateVersion.class)
public class SurveyTemplateVersionDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private Long templateId;
    private Integer versionNo;
    private String versionName;
    private String title;
    private Integer anonymous;
    private Integer oneResponse;
    private Integer limitScope;
    private Integer answerMode;
    private Integer bizKeyType;
    private String layoutJson;
    private Integer status;
}
