package org.dromara.survey.survey.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.survey.survey.domain.dto.SurveyQueryDto;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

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
     * 问卷名称或编号（模糊匹配，名称匹配 title，编号匹配 id）
     */
    @Size(max = 200, message = "查询关键字长度不能超过{max}个字符")
    private String keyword;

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

    /**
     * 支持语言枚举码：0简体中文 1繁体中文 2英文 3韩文 4日文（匹配问卷当前版本支持语言）
     */
    private Integer supportLang;

    /**
     * 创建时间（精确匹配，格式 yyyy-MM-dd HH:mm:ss）
     */
    private Date createTime;

    /**
     * 创建时间范围开始（含，格式 yyyy-MM-dd HH:mm:ss）
     */
    private Date createTimeStart;

    /**
     * 创建时间范围结束（含，格式 yyyy-MM-dd HH:mm:ss）
     */
    private Date createTimeEnd;
}
