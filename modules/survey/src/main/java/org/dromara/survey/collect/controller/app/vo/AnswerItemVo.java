package org.dromara.survey.collect.controller.app.vo;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

@Data
public class AnswerItemVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long questionId;
    private List<String> options;
    private String text;
    private BigDecimal ratingValue;
    private JsonNode json;
}
