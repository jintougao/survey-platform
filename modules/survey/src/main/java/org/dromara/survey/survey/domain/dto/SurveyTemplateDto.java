package org.dromara.survey.survey.domain.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.survey.domain.SurveyTemplate;

/**
 * 问卷模板 DTO
 */
@Data
@AutoMapper(target = SurveyTemplate.class)
public class SurveyTemplateDto implements Serializable {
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
     * 模板分类（字典 survey_template_category）
     */
    private String category;

    /**
     * 标签 JSON 数组，如 ["门诊","满意度"]（多标签筛选）
     */
    private String tags;

    /**
     * 填写说明（模板描述/使用说明）
     */
    private String description;

    /**
     * 题目数冗余（当前启用版本题目数，未启用取最新版本）
     */
    private Integer questionCount;

    /**
     * 归属机构ID
     */
    private Long deptId;

    /**
     * 归属机构名称
     */
    private String deptName;

    /**
     * 是否公共：1公共（全机构可见） 0私有（仅归属机构/创建人）
     */
    private Integer isPublic;

    /**
     * 模板状态：0草稿 1启用 2停用 9删除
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
     * 已创建的最大版本号
     */
    private Integer latestVersionNo;

    /**
     * 排序号（升序）
     */
    private Integer sortOrder;

    /**
     * 创建人用户ID（查询条件 / 审计字段）
     */
    private Long creator;

    /**
     * 更新时间（查询条件 / 审计字段）
     */
    private java.util.Date updateTime;

    /**
     * 更新时间范围开始（查询条件，含）
     */
    private java.util.Date updateTimeStart;

    /**
     * 更新时间范围结束（查询条件，含）
     */
    private java.util.Date updateTimeEnd;

}
