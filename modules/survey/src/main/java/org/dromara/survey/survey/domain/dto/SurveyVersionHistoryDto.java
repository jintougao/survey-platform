package org.dromara.survey.survey.domain.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 问卷版本历史 DTO（版本设置 + 题目 + 逻辑规则 + 审批人/当前版本标识）
 */
@Data
public class SurveyVersionHistoryDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 版本设置
     */
    private SurveyVersionDto version;

    /**
     * 是否当前生效版本
     */
    private Boolean current;

    /**
     * 审批人姓名（最近一次审批处理人）
     */
    private String approverName;

    /**
     * 审批时间（最近一次审批处理时间）
     */
    private Date approveTime;

    /**
     * 问卷类型：1门诊 2住院 3职工 4职能部门 5医技部门 6其他
     */
    private Integer surveyType;

    /**
     * 版本题目列表
     */
    private List<VersionQuestionDto> questions;

    /**
     * 版本逻辑规则
     */
    private List<LogicRuleDto> logicRules;
}
