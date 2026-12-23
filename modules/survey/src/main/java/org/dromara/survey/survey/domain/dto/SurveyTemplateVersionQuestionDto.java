package org.dromara.survey.survey.domain.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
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

    // ---------- 题目库内容（模板快照题目预览用，联表填充） ----------

    private Integer questionType;
    private Integer ratingMode;
    private Integer lang;
    private String questionTitle;
    private String questionText;
    private String fillHint;
    private String options;
    private String optionsSchema;
    private Integer textMaxLength;
    private BigDecimal minValue;
    private BigDecimal maxValue;
}
