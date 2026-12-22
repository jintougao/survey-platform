package org.dromara.survey.survey.controller.web.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.survey.survey.service.dto.SurveyDto;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 问卷列表 VO（前端出参，仅 Controller 层使用）
 */
@Data
@AutoMapper(target = SurveyDto.class)
public class SurveyVo implements Serializable {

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
     * 问卷状态：0草稿 1待审批 2已发布 3已下线
     */
    private Integer status;

    /**
     * 问卷状态中文名（服务端按枚举翻译，便于前端直接展示）
     */
    private String statusLabel;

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
     * 问卷类型：1门诊 2住院 3职工 4职能部门 5医技部门 6其他
     */
    private Integer surveyType;

    /**
     * 可见范围：1全院通用 2科室自建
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
     * 更新时间
     */
    private Date updateTime;
}
