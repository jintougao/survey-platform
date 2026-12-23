package org.dromara.survey.survey.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 版本最近一次审批摘要 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class VersionApprovalBriefDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 版本ID
     */
    private Long versionId;

    /**
     * 审批处理人姓名
     */
    private String approverName;

    /**
     * 审批处理时间
     */
    private Date approveTime;
}
