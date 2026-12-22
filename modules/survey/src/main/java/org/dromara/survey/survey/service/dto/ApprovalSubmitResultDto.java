package org.dromara.survey.survey.service.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 提交审批结果 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApprovalSubmitResultDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long approvalId;
    private Integer versionStatus;
    private List<String> autoPassed;
}
