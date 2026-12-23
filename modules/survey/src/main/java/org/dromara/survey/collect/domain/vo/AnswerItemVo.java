package org.dromara.survey.collect.domain.vo;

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
    /**
     * 版本题目ID（survey_version_question.id）
     */
    private Long questionId;
    /**
     * 选择题选项 key 列表
     */
    private List<String> options;
    /**
     * 填空/文本题作答内容
     */
    private String text;
    /**
     * 评分/量表题作答分值
     */
    private BigDecimal ratingValue;
    /**
     * 结构化作答内容 JSON（矩阵、多空、级联、排序等题型）
     */
    private JsonNode json;
}
