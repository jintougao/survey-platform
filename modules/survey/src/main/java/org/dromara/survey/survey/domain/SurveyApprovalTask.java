package org.dromara.survey.survey.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 问卷审批任务（survey_approval_task）
 */
@Data
@TableName("survey_approval_task")
public class SurveyApprovalTask implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 审批实例ID */
    private Long approvalId;
    /** 审批层级号 */
    private Integer levelNo;
    /** 1或签 2会签 */
    private Integer taskMode;
    /** 要求角色标识 */
    private String requiredRoleKey;
    /** 机构范围：1机构 2全局 */
    private String orgScope;
    /** 机构ID（快照） */
    private Long orgId;
    /** 机构名称（快照） */
    private String orgName;
    /** 处理人ID（会签为指定人；或签为空、首个通过者填入；提交人与审批人同一人自动通过时填提交人） */
    private Long assigneeId;
    /** 处理人姓名（会签为指定人；或签为空、首个通过者填入；提交人与审批人同一人自动通过时填提交人） */
    private String assigneeName;
    /** 0待处理 1已通过 2已驳回 3已失效 */
    private Integer status;
    /** 处理时间 */
    private Date actTime;
    /** 审批意见 */
    @TableField("comment_")
    private String comment;
    /** 创建时间 */
    private Date createTime;
}
