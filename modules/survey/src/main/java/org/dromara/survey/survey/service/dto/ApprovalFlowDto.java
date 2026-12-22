package org.dromara.survey.survey.service.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 审批流程设置 DTO
 */
@Data
public class ApprovalFlowDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private Long deptId;
    private String deptName;
    private Integer level1ApproverType;
    private String level1ApproverValue;
    private Integer level2ApproverType;
    private String level2ApproverValue;
    private Integer timeoutHours;
    private Integer remindFlag;
    private Integer status;
    private Date createTime;
    private Date updateTime;
}
