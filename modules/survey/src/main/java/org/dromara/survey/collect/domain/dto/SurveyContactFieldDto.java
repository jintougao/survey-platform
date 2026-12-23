package org.dromara.survey.collect.domain.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.collect.domain.SurveyContactField;

/**
 * survey_contact_field DTO
 */
@Data
@AutoMapper(target = SurveyContactField.class)
public class SurveyContactFieldDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /** 主键ID */
    private Long id;
    /** 字段名称 */
    private String fieldName;
    /** 1 下拉单选 2 单行文本 3 日期 4 数字 */
    private Integer fieldType;
    /** 下拉选项 JSON（field_type=1） */
    private String options;
    /** 是否必填 */
    private Integer required;
    /** 0 启用 1 停用 9 删除 */
    private Integer status;
    /** 排序 */
    private Integer sortOrder;
}
