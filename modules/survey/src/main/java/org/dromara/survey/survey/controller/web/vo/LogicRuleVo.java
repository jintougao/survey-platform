package org.dromara.survey.survey.controller.web.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 逻辑规则 VO
 */
@Data
public class LogicRuleVo implements Serializable {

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
    private List<String> srcOptionKeys;
    private Long targetQuestionId;
    private Integer targetQuestionNo;
    private Integer jumpEndFlag;
    private Date createTime;
    private Date updateTime;
}
