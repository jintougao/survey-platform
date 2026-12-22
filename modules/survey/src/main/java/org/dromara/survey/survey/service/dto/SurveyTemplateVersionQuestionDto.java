package org.dromara.survey.survey.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.survey.domain.SurveyTemplateVersionQuestion;

/**
 * survey_template_version_question DTO
 */
@Data
@AutoMapper(target = SurveyTemplateVersionQuestion.class)
public class SurveyTemplateVersionQuestionDto implements Serializable {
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
