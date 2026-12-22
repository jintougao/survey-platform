package org.dromara.survey.survey.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.survey.survey.domain.SurveyInfo;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 问卷 DTO（服务层传输对象，对应 survey_info）
 * <p>
 * {@code @AutoMapper(target = SurveyInfo.class)}：由 MapStruct Plus 生成 DTO ↔ 实体转换，
 * 支撑 {@code BaseMapperPlus<SurveyInfo, SurveyDto>} 的 selectVo 系列方法。
 * </p>
 */
@Data
@AutoMapper(target = SurveyInfo.class)
public class SurveyDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    private Long id;

    /**
     * 问卷标题
     */
    private String title;

    /**
     * 封面图URL
     */
    private String coverImage;

    /**
     * 归属机构ID
     */
    private Long deptId;

    /**
     * 归属机构名称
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
     * 必须审批：1是 0否
     */
    private Integer approvalRequired;

    /**
     * 来源模板ID（仅溯源）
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
     * 创建人ID
     */
    private Long creator;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 更新人ID
     */
    private Long updater;

    /**
     * 更新时间
     */
    private Date updateTime;
}
