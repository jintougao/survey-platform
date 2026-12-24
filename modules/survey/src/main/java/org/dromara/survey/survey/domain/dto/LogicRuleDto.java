package org.dromara.survey.survey.domain.dto;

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

    /**
     * 主键ID
     */
    private Long id;
    /**
     * 问卷ID
     */
    private Long surveyId;
    /**
     * 版本ID（规则随版本冻结）
     */
    private Long versionId;
    /**
     * 版本号
     */
    private Integer versionNo;
    /**
     * 1跳题 2选项关联 3题目关联
     */
    private Integer ruleType;
    /**
     * 规则名称/说明（展示、导出Word用）
     */
    private String ruleName;
    /**
     * 源题目ID（版本题目ID，survey_version_question.id；须为选择型0/1/4）
     */
    private Long srcQuestionId;
    /**
     * 源题目序号（冗余，便于排序与校验）
     */
    private Integer srcQuestionNo;
    /**
     * 触发选项JSON数组:["A","B"];跳题/题目关联必填;选项关联为空=源题全部已选项;不建索引(冲突校验按version_id+src_question_id加载内存比对)
     */
    private String srcOptionKeys;
    /**
     * 目标题目ID（版本题目ID，survey_version_question.id）；跳题“直接结束问卷”时为空
     */
    private Long targetQuestionId;
    /**
     * 目标题目序号；跳题“直接结束问卷”时为空
     */
    private Integer targetQuestionNo;
    /**
     * 仅rule_type=1:1直接结束问卷 0否
     */
    private Integer jumpEndFlag;
    /**
     * 创建人ID
     */
    private Long creator;
    /**
     * 创建时间
     */
    private Date createTime;
    /**
     * 更新人ID
     */
    private Long updater;
    /**
     * 更新时间
     */
    private Date updateTime;
}
