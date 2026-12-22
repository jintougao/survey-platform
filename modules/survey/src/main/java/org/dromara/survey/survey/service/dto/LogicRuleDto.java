package org.dromara.survey.survey.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.survey.survey.domain.SurveyLogicRule;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 逻辑规则 DTO（同时作为 Mapper 的转换目标）
 */
@Data
@AutoMapper(target = SurveyLogicRule.class)
public class LogicRuleDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long surveyId;
    private Long versionId;
    private Integer versionNo;
    private Integer ruleType;
    private String ruleName;
    private Long srcQuestionId;
    private Integer srcQuestionNo;
    private String srcOptionKeys;
    private Long targetQuestionId;
    private Integer targetQuestionNo;
    private Integer jumpEndFlag;
    private Long creator;
    private Date createTime;
    private Long updater;
    private Date updateTime;
}
