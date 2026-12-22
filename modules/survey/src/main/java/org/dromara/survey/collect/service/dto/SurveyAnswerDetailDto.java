package org.dromara.survey.collect.service.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 答卷明细 DTO
 */
@Data
public class SurveyAnswerDetailDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private Long answerId;
    private Long questionId;
    private String answerOptions;
    private String answerText;
    private BigDecimal ratingValue;
    private Integer scoreFlag;
    private BigDecimal userScore;
    private BigDecimal fullScore;
    private String answerJson;
}
