package org.dromara.survey.collect.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;
import java.util.Date;

/**
 * survey_patient 实体（由 DDL 生成）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_patient")
public class SurveyPatient extends SurveyBaseEntity {

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 患者编号（对外展示） */
    @TableField("patient_no")
    private String patientNo;
    /** 姓名（脱敏展示） */
    @TableField("name_masked")
    private String nameMasked;
    /** 手机号脱敏 */
    @TableField("phone_masked")
    private String phoneMasked;
    /** 手机号哈希（用于合并归集） */
    @TableField("phone_hash")
    private String phoneHash;
    /** 关联系统用户（答卷 user_id 来源） */
    @TableField("user_id")
    private Long userId;
    /** 归集键：U:{userId} 或 P:{phoneHash} */
    @TableField("merge_key")
    private String mergeKey;
    /** 1 答卷自动沉淀 2 手工录入 */
    private Integer source;
    /** 累计答卷数 */
    @TableField("answer_count")
    private Integer answerCount;
    /** 最近答卷时间 */
    @TableField("last_answer_time")
    private Date lastAnswerTime;
}
