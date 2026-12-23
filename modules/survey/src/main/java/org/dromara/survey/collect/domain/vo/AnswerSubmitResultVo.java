package org.dromara.survey.collect.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

@Data
public class AnswerSubmitResultVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 答卷ID
     */
    private Long answerId;
    /**
     * 修订号（首次提交为 1，修订递增）
     */
    private Integer revision;
    /**
     * 提交时间
     */
    private Date submitTime;
}
