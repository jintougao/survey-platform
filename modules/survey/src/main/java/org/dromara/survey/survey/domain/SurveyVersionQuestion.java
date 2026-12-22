package org.dromara.survey.survey.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;

/**
 * 问卷版本题目关系表 survey_version_question
 * <p>id 即“版本题目ID”，答卷明细/逻辑规则/翻译/附件均引用本 id；卷内配置与题目库内容分离。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_version_question")
public class SurveyVersionQuestion extends SurveyBaseEntity {

    /**
     * 主键ID（版本题目ID）
     */
    @TableId("id")
    private Long id;

    /**
     * 问卷ID
     */
    private Long surveyId;

    /**
     * 问卷版本ID
     */
    private Long versionId;

    /**
     * 版本号冗余
     */
    private Integer versionNo;

    /**
     * 题目库题目ID（question.id）
     */
    private Long questionId;

    /**
     * 卷内序号（版本内唯一）
     */
    private Integer questionNo;

    /**
     * 题目码号（如 Q-01，仅展示/导出）
     */
    private String questionCode;

    /**
     * 是否必答：1是 0否
     */
    private Integer required;

    /**
     * 条件规则JSON
     */
    private String ruleJson;

    /**
     * 是否配置逻辑：1是 0否
     */
    private Integer logicFlag;

    /**
     * 温馨提醒文案
     */
    private String reminderText;

    /**
     * 关联科室 JSON 数组
     */
    private String relatedDepts;

    /**
     * 卷内归属部门ID
     */
    private Long deptId;

    /**
     * 卷内归属部门名称
     */
    private String deptName;

    /**
     * 排序号
     */
    private Integer sortOrder;

    /**
     * 启用状态：0启用 1停用 9删除（卷内启停）
     */
    private Integer enable;
}
