package org.dromara.survey.survey.domain.vo;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.Size;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.survey.survey.domain.dto.QuestionSaveDto;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 题目新增/修改入参 VO
 */
@Data
@AutoMapper(target = QuestionSaveDto.class, reverseConvertGenerate = false)
public class QuestionSaveVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 版本题目ID（关系行ID，修改时必填）
     */
    private Long id;

    /**
     * 引用已有题目库题目ID（新增时可选；为空表示新建题目库行）
     */
    private Long questionId;

    // ---------- 题目库内容 ----------

    private Integer questionType;
    private Integer ratingMode;
    private Integer lang;

    @Size(max = 500, message = "题目标题长度不能超过{max}个字符")
    private String questionTitle;

    private String questionText;

    @Size(max = 500, message = "填写提示长度不能超过{max}个字符")
    private String fillHint;

    private JsonNode options;
    private JsonNode optionsSchema;
    private Integer textMaxLength;
    private BigDecimal minValue;
    private BigDecimal maxValue;
    private Integer belongScope;
    private Long deptId;

    @Size(max = 200, message = "归属科室名称长度不能超过{max}个字符")
    private String deptName;

    /**
     * 题目库级关联科室ID（可选）
     */
    private Long relatedDeptId;

    // ---------- 卷内关系配置 ----------

    private Integer questionNo;

    @Size(max = 32, message = "题目码号长度不能超过{max}个字符")
    private String questionCode;

    private Integer required;
    private JsonNode ruleJson;

    @Size(max = 500, message = "温馨提醒文案长度不能超过{max}个字符")
    private String reminderText;

    private JsonNode relatedDepts;
    private Long relationDeptId;

    @Size(max = 200, message = "卷内归属部门名称长度不能超过{max}个字符")
    private String relationDeptName;

    private Integer sortOrder;
    private Integer enable;
}
