package org.dromara.survey.survey.controller.web.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.survey.survey.service.dto.VersionQuestionDto;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 版本题目（卷内配置 + 题目内容）VO
 */
@Data
@AutoMapper(target = VersionQuestionDto.class)
public class VersionQuestionVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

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
