package org.dromara.survey.survey.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.survey.survey.domain.SurveyVersionQuestion;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 问卷版本题目关系 DTO
 */
@Data
@AutoMapper(target = SurveyVersionQuestion.class)
public class SurveyVersionQuestionDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long surveyId;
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
    private Long creator;
    private Date createTime;
    private Long updater;
    private Date updateTime;
}
