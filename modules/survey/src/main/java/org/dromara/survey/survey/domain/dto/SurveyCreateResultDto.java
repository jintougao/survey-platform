package org.dromara.survey.survey.domain.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 新建问卷/版本结果 DTO
 */
@Data
public class SurveyCreateResultDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long surveyId;
    private Long versionId;
    private Integer versionNo;
    /** 当前题目数（模板快照题 + 批量初始题） */
    private Integer questionCount;
    /** 引用模板时记录来源模板ID */
    private Long sourceTemplateId;
    /** 引用模板时记录来源模板版本号 */
    private Integer sourceTemplateVersionNo;
}
