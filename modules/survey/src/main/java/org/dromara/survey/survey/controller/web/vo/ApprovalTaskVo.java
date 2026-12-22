package org.dromara.survey.survey.controller.web.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

@Data
public class ApprovalTaskVo implements Serializable {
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
