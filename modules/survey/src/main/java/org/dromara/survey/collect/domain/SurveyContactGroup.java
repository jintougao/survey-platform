package org.dromara.survey.collect.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;

/**
 * survey_contact_group 实体（由 DDL 生成）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_contact_group")
public class SurveyContactGroup extends SurveyBaseEntity {

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 分组名称（如"内科门诊"） */
    @TableField("group_name")
    private String groupName;
    /** 上级分组 */
    @TableField("parent_id")
    private Long parentId;
    /** 祖级路径（RuoYi 树风格） */
    private String ancestors;
    /** 关联组织科室（可空） */
    @TableField("dept_id")
    private Long deptId;
    /** 排序 */
    @TableField("sort_order")
    private Integer sortOrder;
    /** 0 正常 1 停用 9 删除 */
    private Integer status;
}
