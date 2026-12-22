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

    @TableId("id")
    private Long id;
    private Long approvalId;
    private Integer levelNo;
    /** 1或签 2会签 */
    private Integer taskMode;
    private String requiredRoleKey;
    private String orgScope;
    private Long orgId;
    private String orgName;
    private Long assigneeId;
    private String assigneeName;
    /** 0待处理 1已通过 2已驳回 3已失效 */
    private Integer status;
    private Date actTime;
    @TableField("comment_")
    private String comment;
    private Date createTime;
}
