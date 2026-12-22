package org.dromara.survey.survey.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 问卷审批实例（survey_approval，仅 create_time，无 creator/updater 列）
 */
@Data
@TableName("survey_approval")
public class SurveyApproval implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId("id")
    private Long id;
    private Long surveyId;
    private Long versionId;
    private Integer versionNo;
    private String title;
    /** 0审批中 1已通过 2已驳回 3已撤销 */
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
}
