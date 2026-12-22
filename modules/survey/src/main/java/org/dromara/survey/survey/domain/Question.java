package org.dromara.survey.survey.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;

import java.math.BigDecimal;

/**
 * 题目库表 question（最小题目内容，可被问卷版本/模板版本共享引用）
 * <p>见《问卷题目架构设计》§3.5 / script/sql/survey_schema.sql。
 * 注意：实际 DDL 表名为 {@code question}（文档中称 survey_question）。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("question")
public class Question extends SurveyBaseEntity {

    /**
     * 主键ID（题目库题目ID）
     */
    @TableId("id")
    private Long id;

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
    private String deptName;

    /**
     * 关联科室ID（可选；题目库级单值关联，区别于关系行 related_depts 卷内多选关联科室）
     */
    private Long relatedDeptId;

    /**
     * 启用状态：0启用 1停用 9删除（停用/删除后不可被新引用）
     */
    private Integer enable;
}
