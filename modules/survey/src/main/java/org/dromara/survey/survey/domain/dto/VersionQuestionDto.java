package org.dromara.survey.survey.domain.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 版本题目合并 DTO（关系行卷内配置 + 题目库内容），用于预览与作答详情
 */
@Data
public class VersionQuestionDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 版本题目ID（关系行ID） */
    private Long relationId;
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

    /** 0单选 1多选 2评分 3长文本 4下拉 5短文本 6多空填空 7矩阵 8级联 9排序 10文件上传 */
    private Integer questionType;
    /** 评分题量表模式（仅question_type=2）：0数值量表 1选项量表 */
    private Integer ratingMode;
    /** 题目源语言枚举：0简体中文 1繁体中文 2英文 3韩文 4日文 */
    private Integer lang;
    /** 题目标题（源语言） */
    private String questionTitle;
    /** 题干（富文本，源语言） */
    private String questionText;
    /** 填写提示（源语言） */
    private String fillHint;
    /** 选项JSON（选择题选项 / 排序题候选项 / 评分题选项量表） */
    private String options;
    /** 复杂题型契约JSON */
    private String optionsSchema;
    /** 文本/填空最大长度 */
    private Integer textMaxLength;
    /** 评分题最小值（保存时同步） */
    private BigDecimal minValue;
    /** 评分题最大值即满分（保存时同步） */
    private BigDecimal maxValue;
}
