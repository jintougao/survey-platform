package org.dromara.survey.survey.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 题目批量设计结果 VO
 */
@Data
public class QuestionBatchSaveResultVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 题目保存结果（顺序与入参 questions 一致）
     */
    private List<QuestionSaveResultVo> questions;

    /**
     * 逻辑规则数量（未传 logicRules 时为 null）
     */
    private Integer logicRuleCount;
}
