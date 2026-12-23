package org.dromara.survey.survey.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;

/**
 * survey_template 实体（由 DDL 生成）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_template")
public class SurveyTemplate extends SurveyBaseEntity {

    /**
     * 主键ID
     */
    @TableId("id")
    private Long id;
    /**
     * 模板名称
     */
    private String name;
    /**
     * 模板分类（建议接入字典survey_template_category）
     */
    private String category;
    /**
     * 标签JSON数组:["门诊","满意度"]（多标签筛选）
     */
    private String tags;
    /**
     * 填写说明（模板描述/使用说明，模板库展示）
     */
    private String description;
    /**
     * 题目数冗余（列表展示/筛选：当前启用版本题目数，未启用取最新版本；题目保存/版本启用时刷新）
     */
    @TableField("question_count")
    private Integer questionCount;
    /**
     * 归属机构ID（可选）
     */
    @TableField("dept_id")
    private Long deptId;
    /**
     * 归属机构名称（可选）
     */
    @TableField("dept_name")
    private String deptName;
    /**
     * 是否公共：1公共（全机构可见） 0私有（仅归属机构/创建人）
     */
    @TableField("is_public")
    private Integer isPublic;
    /**
     * 0草稿 1启用 2停用 9删除
     */
    private Integer status;
    /**
     * 当前启用版本ID
     */
    @TableField("active_version_id")
    private Long activeVersionId;
    /**
     * 当前启用版本号
     */
    @TableField("active_version_no")
    private Integer activeVersionNo;
    /**
     * 已创建最大版本号
     */
    @TableField("latest_version_no")
    private Integer latestVersionNo;
    /**
     * 排序号
     */
    @TableField("sort_order")
    private Integer sortOrder;
}
