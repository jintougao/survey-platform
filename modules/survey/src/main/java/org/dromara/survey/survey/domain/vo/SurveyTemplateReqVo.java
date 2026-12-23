package org.dromara.survey.survey.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.survey.survey.domain.dto.SurveyTemplateDto;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 问卷模板分页查询入参 VO（仅 Controller 层使用，转成 SurveyTemplateDto 后进入 Service）
 */
@Data
@AutoMapper(target = SurveyTemplateDto.class, reverseConvertGenerate = false)
public class SurveyTemplateReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 模板名称（模糊匹配）
     */
    @Size(max = 200, message = "模板名称长度不能超过{max}个字符")
    private String name;

    /**
     * 模板标签（模糊匹配，如 门诊 / 满意度）
     */
    @Size(max = 500, message = "模板标签长度不能超过{max}个字符")
    private String tags;

    /**
     * 创建人用户ID
     */
    private Long creator;

    /**
     * 模板状态：0草稿 1启用 2停用 9删除
     */
    private Integer status;

    /**
     * 更新时间（精确匹配，格式 yyyy-MM-dd HH:mm:ss）
     */
    private Date updateTime;

    /**
     * 更新时间范围开始（含，格式 yyyy-MM-dd HH:mm:ss）
     */
    private Date updateTimeStart;

    /**
     * 更新时间范围结束（含，格式 yyyy-MM-dd HH:mm:ss）
     */
    private Date updateTimeEnd;
}
