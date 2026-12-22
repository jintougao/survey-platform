package org.dromara.survey.survey.controller.web.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.survey.service.dto.SurveyTemplateVersionQuestionDto;

/**
 * SurveyTemplateVersionQuestion VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyTemplateVersionQuestionDto.class)
public class SurveyTemplateVersionQuestionVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private Long templateId;
    private Long versionId;
    private Integer versionNo;
    private Long questionId;
    private Integer questionNo;
    private String questionCode;
    private Integer required;
    private String ruleJson;
    private Integer logicFlag;
    private String reminderText;
    private String relatedDepts;
    private Long deptId;
    private String deptName;
    private Integer sortOrder;
    private Integer enable;
}
