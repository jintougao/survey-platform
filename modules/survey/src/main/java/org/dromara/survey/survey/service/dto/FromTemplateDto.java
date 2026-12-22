package org.dromara.survey.survey.service.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 引用模板创建问卷 DTO
 */
@Data
public class FromTemplateDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long templateVersionId;
    private String title;
    private Long deptId;
    private String deptName;
    private Integer surveyType;
    private Integer anonymous;
    private Integer oneResponse;
    private Integer limitScope;
    private Integer answerMode;
    private Integer bizKeyType;
}
