package org.dromara.survey.collect.service.dto;

import lombok.Data;
import org.dromara.survey.engine.question.AnswerRenderVo;

import java.io.Serial;
import java.io.Serializable;

/**
 * 答卷详情单题回显 DTO
 */
@Data
public class AnswerRenderItemDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /** 版本题目ID（survey_version_question.id） */
    private Long questionId;
    private Integer questionNo;
    private Integer questionType;
    private String questionTitle;
    private Integer required;
    private Integer answered;
    private AnswerRenderVo render;
}
