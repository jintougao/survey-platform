package org.dromara.survey.survey.service.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 版本题目合并 DTO（关系行卷内配置 + 题目库内容），用于预览与作答详情
 */
@Data
public class VersionQuestionDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 版本题目ID（关系行ID） */
    private Long relationId;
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
