package org.dromara.survey.collect.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 答卷明细表 survey_answer_detail
 */
@Data
@TableName("survey_answer_detail")
public class SurveyAnswerDetail implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId("id")
    private Long id;
    private Long answerId;
    /** 版本题目ID（survey_version_question.id） */
    private Long questionId;
    private String answerOptions;
    private String answerText;
    private BigDecimal ratingValue;
    private Integer scoreFlag;
    private BigDecimal userScore;
    private BigDecimal fullScore;
    private String answerJson;
}
