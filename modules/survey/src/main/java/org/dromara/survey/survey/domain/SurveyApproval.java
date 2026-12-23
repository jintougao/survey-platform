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

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 问卷ID */
    private Long surveyId;
    /** 版本ID */
    private Long versionId;
    /** 版本号快照 */
    private Integer versionNo;
    /** 问卷标题快照 */
    private String title;
    /** 0审批中 1已通过 2已驳回 3已撤销 */
    private Integer status;
    /** 审批流JSON快照 */
    private String flowSnapshot;
    /** 当前审批层级 */
    private Integer currentLevel;
    /** 总审批层级数 */
    private Integer totalLevels;
    /** 提交人机构ID（快照） */
    private Long orgId;
    /** 提交人机构名称（快照） */
    private String orgName;
    /** 提交人ID */
    private Long submitterId;
    /** 提交人姓名 */
    private String submitterName;
    /** 提交说明（本次提审说明，可空） */
    private String submitNote;
    /** 版本内提审轮次（从1开始；驳回/撤回后重提递增） */
    private Integer submitSeq;
    /** 提交时间 */
    private Date submitTime;
    /** 结束时间 */
    private Date finishTime;
    /** 创建时间 */
    private Date createTime;
}
