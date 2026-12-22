package org.dromara.survey.operation.service.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 待建单候选 DTO
 */
@Data
public class TicketCandidateDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Integer sourceType;
    private Long sourceRefId;
    private String sourceDesc;
    private String reasonLabel;
    private Long surveyId;
    private Long deptId;
    private String deptName;
    /** 触发规则编码（如一键建单时回传 R01 用于 dedup_key 幂等） */
    private String ruleCode;
}
