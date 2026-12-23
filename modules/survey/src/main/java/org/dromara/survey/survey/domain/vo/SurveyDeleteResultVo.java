package org.dromara.survey.survey.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 问卷删除结果 VO
 */
@Data
public class SurveyDeleteResultVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 是否删除成功
     */
    private Boolean success;

    /**
     * 已回收数据数量（删除失败时返回，用于提示不可删除原因）
     */
    private Long answerCount;

    /**
     * 失败原因
     */
    private String message;
}
