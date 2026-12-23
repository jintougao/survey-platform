package org.dromara.survey.survey.domain.vo;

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

    /**
     * 版本题目关系ID
     */
    private Long relationId;
    /**
     * 题目库题目ID
     */
    private Long questionId;
    /**
     * 题目序号
     */
    private Integer questionNo;
}
