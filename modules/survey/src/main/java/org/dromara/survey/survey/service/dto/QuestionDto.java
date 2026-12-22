package org.dromara.survey.survey.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.survey.survey.domain.Question;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 题目库 DTO
 */
@Data
@AutoMapper(target = Question.class)
public class QuestionDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;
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
    private Integer belongScope;
    private Long deptId;
    private String deptName;
    private Long relatedDeptId;
    private Integer enable;
    private Long creator;
    private Date createTime;
    private Long updater;
    private Date updateTime;
}
