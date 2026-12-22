package org.dromara.survey.survey.controller.web.vo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.survey.survey.service.dto.SurveyQueryDto;

import java.io.Serial;
import java.io.Serializable;

/**
 * 问卷分页查询入参 VO（仅 Controller 层使用，转成 {@link SurveyQueryDto} 后进入 Service）
 */
@Data
@AutoMapper(target = SurveyQueryDto.class, reverseConvertGenerate = false)
public class SurveyPageReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 问卷标题（模糊匹配）
     */
    @Size(max = 200, message = "问卷标题长度不能超过{max}个字符")
    private String title;

    /**
     * 问卷状态：0草稿 1待审批 2已发布 3已下线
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
