package org.dromara.survey.operation.controller.web.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

@Data
public class TicketCandidateVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Integer sourceType;
    private Long sourceRefId;
    private String sourceDesc;
    private String reasonLabel;
    private Long surveyId;
    private Long deptId;
    private String deptName;
    private String ruleCode;
}
