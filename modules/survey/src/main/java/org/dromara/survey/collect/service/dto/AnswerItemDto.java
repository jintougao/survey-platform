package org.dromara.survey.collect.service.dto;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 单个题目作答项 DTO
 */
@Data
public class AnswerItemDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /** 版本题目ID（survey_version_question.id） */
    private Long questionId;
    private List<String> options;
    private String text;
    private BigDecimal ratingValue;
    private JsonNode json;
}
