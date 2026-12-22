package org.dromara.survey.survey.service.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 问卷分页查询条件 DTO（服务层入参，由 Controller 的 ReqVo 转换而来）
 */
@Data
public class SurveyQueryDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 问卷标题（模糊匹配）
     */
    private String title;

    /**
     * 问卷状态：0草稿 1待审批 2已发布 3已下线（已删除 9 不参与列表查询）
     */
    private Integer status;

    /**
     * 问卷类型：1门诊 2住院 3职工 4职能部门 5医技部门 6其他
     */
    private Integer surveyType;

    /**
     * 可见范围：1全院通用 2科室自建
     */
    private Integer belongScope;

    /**
     * 归属机构ID
     */
    private Long deptId;
}
