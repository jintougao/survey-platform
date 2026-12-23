package org.dromara.survey.survey.domain.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.survey.survey.domain.SurveyVersionQuestion;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 问卷版本题目关系 DTO
 */
@Data
@AutoMapper(target = SurveyVersionQuestion.class)
public class SurveyVersionQuestionDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID（版本题目ID；答卷明细/逻辑规则/翻译/附件均引用本ID） */
    private Long id;
    /** 问卷ID */
    private Long surveyId;
    /** 问卷版本ID */
    private Long versionId;
    /** 版本号冗余 */
    private Integer versionNo;
    /** 题目库题目ID（question.id；共享不可变题目内容） */
    private Long questionId;
    /** 卷内序号（应用层校验唯一；逻辑规则/规则表达式引用） */
    private Integer questionNo;
    /** 题目码号（如 Q-01，仅展示/导出/逻辑可视化） */
    private String questionCode;
    /** 是否必答：1是 0否（规则required可在求值期覆盖） */
    private Integer required;
    /** 条件规则JSON:{visible?:Condition,required?:Condition};Condition={op:AND|OR,conditions:[...]}或{field,op,value} */
    private String ruleJson;
    /** 是否配置逻辑:1是 0否(保存/删除逻辑规则时同步维护) */
    private Integer logicFlag;
    /** 温馨提醒文案（提交前统一提醒） */
    private String reminderText;
    /** 关联科室 JSON:[{deptId,deptName}] */
    private String relatedDepts;
    /** 卷内归属部门ID（可选，随行快照） */
    private Long deptId;
    /** 卷内归属部门名称（可选，随行快照） */
    private String deptName;
    /** 排序号 */
    private Integer sortOrder;
    /** 启用状态：0启用 1停用 9删除 */
    private Integer enable;
    /** 创建人ID */
    private Long creator;
    /** 创建时间 */
    private Date createTime;
    /** 更新人ID */
    private Long updater;
    /** 更新时间 */
    private Date updateTime;
}
