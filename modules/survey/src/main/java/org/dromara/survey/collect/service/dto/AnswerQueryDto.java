package org.dromara.survey.collect.service.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 答卷列表查询 DTO
 */
@Data
public class AnswerQueryDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long surveyId;
    private Integer validFlag;
    private Integer pool;
    private Integer anonymityLevel;
    private String channelCode;
    private Integer visitType;
    private Long visitDeptId;
}
