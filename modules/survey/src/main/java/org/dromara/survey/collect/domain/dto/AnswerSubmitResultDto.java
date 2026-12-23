package org.dromara.survey.collect.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 答卷提交结果 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnswerSubmitResultDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /** 答卷ID */
    private Long answerId;
    /** 修订号（首次提交为 1，修订递增） */
    private Integer revision;
    /** 提交时间 */
    private Date submitTime;
}
