package org.dromara.survey.survey.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import org.dromara.survey.survey.domain.dto.SurveyTemplateVersionQuestionDto;

/**
 * SurveyTemplateVersionQuestion VO（出参 / 入参；含题目库内容，模板快照题目预览用）
 */
@Data
@AutoMapper(target = SurveyTemplateVersionQuestionDto.class)
public class SurveyTemplateVersionQuestionVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 主键ID（模板题目ID）
     */
    private Long id;
    /**
     * 模板ID
     */
    private Long templateId;
    /**
     * 模板版本ID
     */
    private Long versionId;
    /**
     * 版本号冗余
     */
    private Integer versionNo;
    /**
     * 题目库题目ID（question.id；共享不可变题目内容）
     */
    private Long questionId;
    /**
     * 模板内序号（应用层校验唯一）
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
     * 条件规则JSON（同survey_version_question.rule_json）
     */
    private String ruleJson;
    /**
     * 是否配置逻辑:1是 0否（模板本期不配置逻辑规则，预留字段保持结构一致）
     */
    private Integer logicFlag;
    /**
     * 温馨提醒文案（提交前统一提醒）
     */
    private String reminderText;
    /**
     * 关联科室 JSON:[{deptId,deptName}]
     */
    private String relatedDepts;
    /**
     * 归属部门ID（可选，随行快照）
     */
    private Long deptId;
    /**
     * 归属部门名称（可选，随行快照）
     */
    private String deptName;
    /**
     * 排序号
     */
    private Integer sortOrder;
    /**
     * 启用状态：0启用 1停用 9删除
     */
    private Integer enable;

    // ---------- 题目库内容（模板快照题目预览用） ----------

    /**
     * 0单选 1多选 2评分 3长文本 4下拉 5短文本 6多空填空 7矩阵 8级联 9排序 10文件上传
     */
    private Integer questionType;
    /**
     * 评分题量表模式（仅question_type=2）：0数值量表 1选项量表
     */
    private Integer ratingMode;
    /**
     * 题目源语言枚举：0简体中文 1繁体中文 2英文 3韩文 4日文
     */
    private Integer lang;
    /**
     * 题目标题（源语言）
     */
    private String questionTitle;
    /**
     * 题干（富文本，源语言）
     */
    private String questionText;
    /**
     * 填写提示（源语言）
     */
    private String fillHint;
    /**
     * 选项JSON（选择题选项 / 排序题候选项 / 评分题选项量表）
     */
    private String options;
    /**
     * 复杂题型契约JSON
     */
    private String optionsSchema;
    /**
     * 文本/填空最大长度
     */
    private Integer textMaxLength;
    /**
     * 评分题最小值（保存时同步）
     */
    private BigDecimal minValue;
    /**
     * 评分题最大值即满分（保存时同步）
     */
    private BigDecimal maxValue;
}
