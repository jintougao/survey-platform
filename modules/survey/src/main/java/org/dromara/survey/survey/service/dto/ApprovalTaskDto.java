package org.dromara.survey.survey.service.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 审批任务 DTO
 */
@Data
public class ApprovalTaskDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private Long approvalId;
    private Integer levelNo;
    private Integer taskMode;
    private String requiredRoleKey;
    private String orgScope;
    private Long orgId;
    private String orgName;
    private Long assigneeId;
    private String assigneeName;
    private Integer status;
    private Date actTime;
    private String comment;
    private Date createTime;
}
