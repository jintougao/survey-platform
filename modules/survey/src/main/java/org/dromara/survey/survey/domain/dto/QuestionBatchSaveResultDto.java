package org.dromara.survey.survey.domain.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 题目批量设计结果 DTO
 */
@Data
public class QuestionBatchSaveResultDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private List<QuestionSaveResultDto> questions;
    private Integer logicRuleCount;
}
