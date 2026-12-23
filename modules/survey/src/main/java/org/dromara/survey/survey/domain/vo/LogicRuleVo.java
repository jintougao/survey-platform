package org.dromara.survey.survey.domain.vo;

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

    /**
     * 主键ID
     */
    private Long id;
    /**
     * 问卷ID
     */
    private Long surveyId;
    /**
     * 版本ID
     */
    private Long versionId;
    /**
     * 版本号
     */
    private Integer versionNo;
    /**
     * 规则类型：1跳题 2选项关联 3题目关联
     */
    private Integer ruleType;
    /**
     * 规则名称/说明
     */
    private String ruleName;
    /**
     * 源题目ID（版本题目ID，须为选择型0/1/4）
     */
    private Long srcQuestionId;
    /**
     * 源题目序号（冗余）
     */
    private Integer srcQuestionNo;
    /**
     * 触发选项JSON数组，如 ["A","B"]；选项关联可空
     */
    private List<String> srcOptionKeys;
    /**
     * 目标题目ID（版本题目ID）；跳题直接结束时为空
     */
    private Long targetQuestionId;
    /**
     * 目标题目序号；跳题直接结束时为空
     */
    private Integer targetQuestionNo;
    /**
     * 仅跳题：1直接结束问卷 0否
     */
    private Integer jumpEndFlag;
    /**
     * 创建时间
     */
    private Date createTime;
    /**
     * 更新时间
     */
    private Date updateTime;
}
