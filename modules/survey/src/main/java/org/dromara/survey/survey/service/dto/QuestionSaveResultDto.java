package org.dromara.survey.survey.service.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 题目保存结果 DTO
 */
@Data
public class QuestionSaveResultDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 版本题目ID（关系行ID）
     */
    private Long relationId;

    /**
     * 题目库题目ID（写时复制后可能变化）
     */
    private Long questionId;

    /**
     * 卷内序号
     */
    private Integer questionNo;
}
