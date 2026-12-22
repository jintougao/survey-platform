package org.dromara.survey.collect.service.dto;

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
    private Long answerId;
    private Integer revision;
    private Date submitTime;
}
