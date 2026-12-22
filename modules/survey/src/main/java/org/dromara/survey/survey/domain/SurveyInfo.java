package org.dromara.survey.survey.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;

import java.util.Date;

/**
 * 满意度问卷主表 survey_info
 * <p>见《问卷题目架构设计》§3.3 / script/sql/survey_schema.sql。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_info")
public class SurveyInfo extends SurveyBaseEntity {

    /**
     * 主键ID
     */
    @TableId("id")
    private Long id;

    /**
     * 问卷标题（最新标题）
     */
    private String title;

    /**
     * 封面图URL
     */
    private String coverImage;

    /**
     * 归属机构ID（可选）
     */
    private Long deptId;

    /**
     * 归属机构名称（可选）
     */
    private String deptName;

    /**
     * 0草稿 1待审批 2已发布 3已下线 9已删除
     */
    private Integer status;

    /**
     * 当前生效版本ID
     */
    private Long activeVersionId;

    /**
     * 当前生效版本号
     */
    private Integer activeVersionNo;

    /**
     * 已创建的最大版本号
     */
    private Integer latestVersionNo;

    /**
     * 必须审批：1是（默认） 0否
     */
    private Integer approvalRequired;

    /**
     * 审批流JSON
     */
    private String approvalFlow;

    /**
     * 来源模板ID（仅溯源，不参与业务逻辑）
     */
    private Long sourceTemplateId;

    /**
     * 来源模板版本号
     */
    private Integer sourceTemplateVersionNo;

    /**
     * 排序号
     */
    private Integer sortOrder;

    /**
     * 备注
     */
    private String remarks;

    /**
     * 1门诊 2住院 3职工 4职能部门 5医技部门 6其他
     */
    private Integer surveyType;

    /**
     * 1全院通用 2科室自建
     */
    private Integer belongScope;

    /**
     * 软删时间（进入回收站）
     */
    private Date delTime;

    /**
     * 软删操作人
     */
    private Long delBy;
}
