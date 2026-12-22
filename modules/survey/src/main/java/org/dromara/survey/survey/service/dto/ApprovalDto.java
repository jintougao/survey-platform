package org.dromara.survey.survey.service.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 审批实例 DTO（含分层任务）
 */
@Data
public class ApprovalDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private Long surveyId;
    private Long versionId;
    private Integer versionNo;
    private String title;
    private Integer status;
    private String flowSnapshot;
    private Integer currentLevel;
    private Integer totalLevels;
    private Long orgId;
    private String orgName;
    private Long submitterId;
    private String submitterName;
    private String submitNote;
    private Integer submitSeq;
    private Date submitTime;
    private Date finishTime;
    private Date createTime;
    private List<ApprovalTaskDto> tasks;
}
