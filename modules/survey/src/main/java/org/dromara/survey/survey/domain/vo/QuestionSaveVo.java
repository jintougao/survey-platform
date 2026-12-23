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
    @Size(max = 500, message = "题目标题长度不能超过{max}个字符")
    private String questionTitle;

    /**
     * 题干（富文本，源语言）
     */
    private String questionText;

    /**
     * 填写提示（源语言）
     */
    @Size(max = 500, message = "填写提示长度不能超过{max}个字符")
    private String fillHint;

    /**
     * 选项JSON（选择题选项 / 排序题候选项 / 评分题选项量表）
     */
    private JsonNode options;
    /**
     * 复杂题型契约JSON
     */
    private JsonNode optionsSchema;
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
    /**
     * 可见范围：1全院通用 2本科室私有
     */
    private Integer belongScope;
    /**
     * 归属科室ID（belong_scope=2 时生效）
     */
    private Long deptId;

    /**
     * 归属科室名称（冗余快照）
     */
    @Size(max = 200, message = "归属科室名称长度不能超过{max}个字符")
    private String deptName;

    /**
     * 题目库级关联科室ID（可选）
     */
    private Long relatedDeptId;

    // ---------- 卷内关系配置 ----------

    /**
     * 卷内序号（版本内唯一）
     */
    private Integer questionNo;

    /**
     * 题目码号（如 Q-01，仅展示/导出）
     */
    @Size(max = 32, message = "题目码号长度不能超过{max}个字符")
    private String questionCode;

    /**
     * 是否必答：1是 0否
     */
    private Integer required;
    /**
     * 条件规则JSON
     */
    private JsonNode ruleJson;

    /**
     * 温馨提醒文案
     */
    @Size(max = 500, message = "温馨提醒文案长度不能超过{max}个字符")
    private String reminderText;

    /**
     * 关联科室 JSON 数组
     */
    private JsonNode relatedDepts;
    /**
     * 卷内归属部门ID（随关系行快照）
     */
    private Long relationDeptId;

    /**
     * 卷内归属部门名称（随关系行快照）
     */
    @Size(max = 200, message = "卷内归属部门名称长度不能超过{max}个字符")
    private String relationDeptName;

    /**
     * 排序号
     */
    private Integer sortOrder;
    /**
     * 启用状态：0启用 1停用 9删除（停用/删除后不可被新引用）
     */
    private Integer enable;
}
