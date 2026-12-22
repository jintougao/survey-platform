package org.dromara.survey.survey.controller.web.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

@Data
public class ApprovalVo implements Serializable {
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
    private List<ApprovalTaskVo> tasks;
}
