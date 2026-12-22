package org.dromara.survey.survey.controller.web.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 题目保存结果 VO
 */
@Data
public class QuestionSaveResultVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long relationId;
    private Long questionId;
    private Integer questionNo;
}
