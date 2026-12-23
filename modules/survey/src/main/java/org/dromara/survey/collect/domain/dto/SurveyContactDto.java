package org.dromara.survey.collect.domain.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.collect.domain.SurveyContact;

/**
 * survey_contact DTO
 */
@Data
@AutoMapper(target = SurveyContact.class)
public class SurveyContactDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /** 主键ID */
    private Long id;
    /** 姓名 */
    private String name;
    /** 手机号（展示脱敏，存储按安全策略） */
    private String phone;
    /** 联系人组 id */
    private Long groupId;
    /** 1 答卷自动沉淀 2 手工录入 */
    private Integer source;
    /** 关联患者档案（可空） */
    private Long patientId;
    /** 自定义字段值 JSON：{fieldId:value} */
    private String customFields;
    /** 备注 */
    private String remark;
    /** 0 正常 1 停用 9 删除 */
    private Integer status;
}
