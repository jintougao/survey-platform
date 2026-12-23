package org.dromara.survey.survey.domain.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 逻辑规则保存入参 DTO
 */
@Data
public class LogicRuleSaveDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Integer ruleType;
    private String ruleName;
    private Long srcQuestionId;
    private Integer srcQuestionNo;
    private List<String> srcOptionKeys;
    private Long targetQuestionId;
    private Integer targetQuestionNo;
    private Integer jumpEndFlag;
}
