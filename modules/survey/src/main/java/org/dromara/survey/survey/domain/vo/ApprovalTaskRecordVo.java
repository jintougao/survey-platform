package org.dromara.survey.survey.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 审批任务/记录 VO（审批待办/已办/审批记录列表项）
 */
@Data
public class ApprovalTaskRecordVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 审批实例ID（审批号）
     */
    private Long approvalId;
    /**
     * 问卷ID
     */
    private Long surveyId;
    /**
     * 版本ID
     */
    private Long versionId;
    /**
     * 版本号快照
     */
    private Integer versionNo;
    /**
     * 问卷名称（标题快照）
     */
    private String title;
    /**
     * 提交人ID
     */
    private Long submitterId;
    /**
     * 提交人姓名
     */
    private String submitterName;
    /**
     * 提交人所属部门ID（快照）
     */
    private Long deptId;
    /**
     * 提交人所属部门名称（快照）
     */
    private String deptName;
    /**
     * 提交说明
     */
    private String submitNote;
    /**
     * 版本内提审轮次
     */
    private Integer submitSeq;
    /**
     * 审批提交时间
     */
    private Date submitTime;
    /**
     * 审批完成时间
     */
    private Date finishTime;
    /**
     * 审批状态：0审批中 1已通过 2已驳回 3已撤销
     */
    private Integer status;
    /**
     * 审批状态中文名
     */
    private String statusLabel;
    /**
     * 当前审批状态：1科室审批 2院级审批 3审批通过 4审批驳回
     * <p>等同于问卷版本的审批状态，不是具体审批任务节点的状态</p>
     */
    private Integer currentApprovalStatus;
    /**
     * 当前审批状态中文名
     */
    private String currentApprovalStatusLabel;
    /**
     * 当前审批层级
     */
    private Integer currentLevel;
    /**
     * 总审批层级数
     */
    private Integer totalLevels;

    /**
     * 审批任务ID（scope=all 时为空）
     */
    private Long taskId;
    /**
     * 任务层级号
     */
    private Integer levelNo;
    /**
     * 任务模式：1或签 2会签
     */
    private Integer taskMode;
    /**
     * 要求角色标识
     */
    private String requiredRoleKey;
    /**
     * 任务状态：0待处理 1已通过 2已驳回 3已失效
     */
    private Integer taskStatus;
    /**
     * 任务状态中文名
     */
    private String taskStatusLabel;
    /**
     * 处理人ID
     */
    private Long assigneeId;
    /**
     * 处理人姓名
     */
    private String assigneeName;
    /**
     * 处理时间
     */
    private Date actTime;
    /**
     * 审批意见
     */
    private String comment;
    /**
     * 任务创建时间
     */
    private Date taskCreateTime;
}
