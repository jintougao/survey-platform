package org.dromara.survey.collect.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.collect.domain.dto.SurveyContactGroupDto;

/**
 * SurveyContactGroup VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyContactGroupDto.class)
public class SurveyContactGroupVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 主键ID
     */
    private Long id;
    /**
     * 分组名称（如"内科门诊"）
     */
    private String groupName;
    /**
     * 上级分组
     */
    private Long parentId;
    /**
     * 祖级路径（RuoYi 树风格）
     */
    private String ancestors;
    /**
     * 关联组织科室（可空）
     */
    private Long deptId;
    /**
     * 排序
     */
    private Integer sortOrder;
    /**
     * 0 正常 1 停用 9 删除
     */
    private Integer status;
}
