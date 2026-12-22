package org.dromara.survey.survey.controller.web.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.survey.service.dto.SurveyTemplateVersionDto;

/**
 * SurveyTemplateVersion VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyTemplateVersionDto.class)
public class SurveyTemplateVersionVo implements Serializable {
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
