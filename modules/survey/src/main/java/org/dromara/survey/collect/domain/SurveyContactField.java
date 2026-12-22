package org.dromara.survey.collect.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;

/**
 * survey_contact_field 实体（由 DDL 生成）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_contact_field")
public class SurveyContactField extends SurveyBaseEntity {

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 字段名称 */
    @TableField("field_name")
    private String fieldName;
    /** 1 下拉单选 2 单行文本 3 日期 4 数字 */
    @TableField("field_type")
    private Integer fieldType;
    /** 下拉选项 JSON（field_type=1） */
    private String options;
    /** 是否必填 */
    private Integer required;
    /** 0 启用 1 停用 9 删除 */
    private Integer status;
    /** 排序 */
    @TableField("sort_order")
    private Integer sortOrder;
}
