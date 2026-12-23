package org.dromara.survey.collect.domain.vo;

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
    /**
     * 题目ID
     */
    private Long questionId;
    /**
     * 题号
     */
    private Integer questionNo;
    /**
     * 题型编码（0-10）
     */
    private Integer questionType;
    /**
     * 题目标题
     */
    private String questionTitle;
    /**
     * 是否必答：1是 0否
     */
    private Integer required;
    /**
     * 是否已作答：1是 0否
     */
    private Integer answered;
    /**
     * 该题作答回显内容
     */
    private AnswerRenderVo render;
}
