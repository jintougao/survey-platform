package org.dromara.survey.analysis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;

/**
 * survey_journey 实体（由 DDL 生成）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_journey")
public class SurveyJourney extends SurveyBaseEntity {

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 流程名称 */
    @TableField("flow_name")
    private String flowName;
    /** 负责人 id */
    @TableField("owner_id")
    private Long ownerId;
    /** 管理员 id 列表（JSON） */
    @TableField("admin_ids")
    private String adminIds;
    /** 成员 id 列表（JSON） */
    @TableField("member_ids")
    private String memberIds;
    /** 状态（0 正常 1 停用） */
    private Integer status;
}
