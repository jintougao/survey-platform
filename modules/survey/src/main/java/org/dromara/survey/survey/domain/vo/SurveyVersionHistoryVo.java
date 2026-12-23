package org.dromara.survey.survey.domain.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 问卷版本历史 VO（在版本设置基础上补充当前版本标识、审批信息、题目与逻辑规则）
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SurveyVersionHistoryVo extends SurveyVersionVo {

    @Serial
    private static final long serialVersionUID = 1L;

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
    private List<VersionQuestionVo> questions;

    /**
     * 版本逻辑规则
     */
    private List<LogicRuleVo> logicRules;
}
