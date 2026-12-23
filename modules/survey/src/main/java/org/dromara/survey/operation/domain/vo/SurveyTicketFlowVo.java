package org.dromara.survey.operation.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.operation.domain.dto.SurveyTicketFlowDto;

/**
 * SurveyTicketFlow VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyTicketFlowDto.class)
public class SurveyTicketFlowVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 主键ID
     */
    private Long id;
    /**
     * 工单 id
     */
    private Long ticketId;
    /**
     * 审批层级（1 科室领导 2 院级管理员；非审批动作为空）
     */
    private Integer levelNo;
    /**
     * CREATE / START_RECTIFY / SUBMIT_RECTIFY / APPROVE / REJECT / READ / CLOSE
     */
    private String action;
    /**
     * 操作人 id
     */
    private Long actorId;
    /**
     * 操作人姓名
     */
    private String actorName;
    /**
     * 操作人角色
     */
    private String actorRole;
    /**
     * 意见（驳回必填）
     */
    private String opinion;
    /**
     * 附件 JSON（fileId 列表）
     */
    private String attachments;
    /**
     * 时间
     */
    private Date createTime;
}
