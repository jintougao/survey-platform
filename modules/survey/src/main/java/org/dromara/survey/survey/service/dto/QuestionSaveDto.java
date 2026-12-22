package org.dromara.survey.survey.service.dto;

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
    private Integer ratingMode;
    private Integer lang;
    private String questionTitle;
    private String questionText;
    private String fillHint;
    private JsonNode options;
    private JsonNode optionsSchema;
    private Integer textMaxLength;
    private BigDecimal minValue;
    private BigDecimal maxValue;
    private Integer belongScope;
    private Long deptId;
    private String deptName;
    private Long relatedDeptId;

    // ---------- 卷内关系配置字段 ----------

    private Integer questionNo;
    private String questionCode;
    private Integer required;
    private JsonNode ruleJson;
    private String reminderText;
    private JsonNode relatedDepts;
    private Long relationDeptId;
    private String relationDeptName;
    private Integer sortOrder;
    private Integer enable;
}
