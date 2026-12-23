package org.dromara.survey.survey.domain.dto;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 题目新增/修改 Service 入参 DTO（题目库内容 + 卷内关系配置）
 */
@Data
public class QuestionSaveDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 版本题目关系ID（修改时必填）
     */
    private Long id;

    /**
     * 引用已有题目库题目ID（新增时可选；为空表示新建题目库行）
     */
    private Long questionId;

    // ---------- 题目库内容字段 ----------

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
    private JsonNode options;
    /** 复杂题型契约JSON */
    private JsonNode optionsSchema;
    /** 文本/填空最大长度 */
    private Integer textMaxLength;
    /** 评分题最小值（保存时同步） */
    private BigDecimal minValue;
    /** 评分题最大值即满分（保存时同步） */
    private BigDecimal maxValue;
    /** 可见范围：1全院通用 2本科室私有 */
    private Integer belongScope;
    /** 归属科室ID（belong_scope=2 时生效） */
    private Long deptId;
    /** 归属科室名称（冗余快照） */
    private String deptName;
    /** 题目库级关联科室ID（可选） */
    private Long relatedDeptId;

    // ---------- 卷内关系配置字段 ----------

    private Integer questionNo;
    /** 题目码号（如 Q-01，仅展示/导出） */
    private String questionCode;
    /** 是否必答：1是 0否 */
    private Integer required;
    /** 条件规则JSON */
    private JsonNode ruleJson;
    /** 温馨提醒文案 */
    private String reminderText;
    /** 关联科室 JSON 数组 */
    private JsonNode relatedDepts;
    /** 卷内归属部门ID（随关系行快照） */
    private Long relationDeptId;
    /** 卷内归属部门名称（随关系行快照） */
    private String relationDeptName;
    /** 排序号 */
    private Integer sortOrder;
    /** 启用状态：0启用 1停用 9删除（停用/删除后不可被新引用） */
    private Integer enable;
}
