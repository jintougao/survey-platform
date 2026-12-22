package org.dromara.survey.operation.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * survey_ticket_flow 实体（由 DDL 生成）
 */
@Data
@TableName("survey_ticket_flow")
public class SurveyTicketFlow implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 工单 id */
    @TableField("ticket_id")
    private Long ticketId;
    /** 审批层级（1 科室领导 2 院级管理员；非审批动作为空） */
    @TableField("level_no")
    private Integer levelNo;
    /** CREATE / START_RECTIFY / SUBMIT_RECTIFY / APPROVE / REJECT / READ / CLOSE */
    private String action;
    /** 操作人 id */
    @TableField("actor_id")
    private Long actorId;
    /** 操作人姓名 */
    @TableField("actor_name")
    private String actorName;
    /** 操作人角色 */
    @TableField("actor_role")
    private String actorRole;
    /** 意见（驳回必填） */
    private String opinion;
    /** 附件 JSON（fileId 列表） */
    private String attachments;
    /** 时间 */
    @TableField("create_time")
    private Date createTime;
}
