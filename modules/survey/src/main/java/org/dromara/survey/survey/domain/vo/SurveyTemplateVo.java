package org.dromara.survey.survey.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

import org.dromara.survey.survey.domain.dto.SurveyTemplateDto;

/**
 * SurveyTemplate VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyTemplateDto.class)
public class SurveyTemplateVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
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
    private Integer questionCount;
    /**
     * 归属机构ID（可选）
     */
    private Long deptId;
    /**
     * 归属机构名称（可选）
     */
    private String deptName;
    /**
     * 是否公共：1公共（全机构可见） 0私有（仅归属机构/创建人）
     */
    private Integer isPublic;
    /**
     * 0草稿 1启用 2停用 9删除
     */
    private Integer status;
    /**
     * 当前启用版本ID
     */
    private Long activeVersionId;
    /**
     * 当前启用版本号
     */
    private Integer activeVersionNo;
    /**
     * 已创建最大版本号
     */
    private Integer latestVersionNo;
    /**
     * 排序号
     */
    private Integer sortOrder;
}
