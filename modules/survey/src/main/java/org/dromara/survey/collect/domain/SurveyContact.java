package org.dromara.survey.collect.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;

/**
 * survey_contact 实体（由 DDL 生成）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_contact")
public class SurveyContact extends SurveyBaseEntity {

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 姓名 */
    private String name;
    /** 手机号（展示脱敏，存储按安全策略） */
    private String phone;
    /** 联系人组 id */
    @TableField("group_id")
    private Long groupId;
    /** 1 答卷自动沉淀 2 手工录入 */
    private Integer source;
    /** 关联患者档案（可空） */
    @TableField("patient_id")
    private Long patientId;
    /** 自定义字段值 JSON：{fieldId:value} */
    @TableField("custom_fields")
    private String customFields;
    /** 备注 */
    private String remark;
    /** 0 正常 1 停用 9 删除 */
    private Integer status;
}
