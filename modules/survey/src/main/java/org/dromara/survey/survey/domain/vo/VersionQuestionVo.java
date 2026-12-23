package org.dromara.survey.survey.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.survey.survey.domain.dto.VersionQuestionDto;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 版本题目（卷内配置 + 题目内容）VO
 */
@Data
@AutoMapper(target = VersionQuestionDto.class)
public class VersionQuestionVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 版本题目关系ID
     */
    private Long relationId;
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
