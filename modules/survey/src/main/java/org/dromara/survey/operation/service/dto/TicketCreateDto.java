package org.dromara.survey.operation.service.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 工单创建 DTO
 */
@Data
public class TicketCreateDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Integer ticketType;
    private String title;
    private Long respDeptId;
    private String respDeptName;
    private Date dueDate;
    private Integer priority;
    private Integer sourceType;
    private Long sourceRefId;
    private String sourceDesc;
    private String requirement;
    private String issueTag;
    private String ruleCode;
    private Long processorId;
    private String processorName;
    private Integer recheckFlag;
    /** 幂等请求键（Idempotency-Key 头，手工建单无 ruleCode 时组成 MANUAL:{key} 去重键） */
    private String idempotencyKey;
}
