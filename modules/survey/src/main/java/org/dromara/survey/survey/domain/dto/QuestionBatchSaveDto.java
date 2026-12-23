package org.dromara.survey.survey.domain.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 题目批量设计入参 DTO
 */
@Data
public class QuestionBatchSaveDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 题目列表（id 为空新增，非空修改/排序） */
    private List<QuestionSaveDto> questions;
    /** 逻辑规则列表（可选；为 null 表示不改规则，空数组表示清空全部） */
    private List<LogicRuleSaveDto> logicRules;
}
