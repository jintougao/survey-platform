package org.dromara.survey.collect.controller.web.vo;

import lombok.Data;
import org.dromara.survey.engine.question.AnswerRenderVo;

import java.io.Serial;
import java.io.Serializable;

/**
 * 答卷详情单题回显 VO
 */
@Data
public class AnswerRenderItemVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long questionId;
    private Integer questionNo;
    private Integer questionType;
    private String questionTitle;
    private Integer required;
    private Integer answered;
    private AnswerRenderVo render;
}
