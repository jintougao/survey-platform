package org.dromara.survey.survey.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

@Data
public class ApprovalTaskVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 审批任务ID
     */
    private Long id;
    /**
     * 审批实例ID
     */
    private Long approvalId;
    /**
     * 审批层级：1一级审批 2二级审批
     */
    private Integer levelNo;
    /**
     * 审批层级中文名
     */
    private String levelLabel;
    /**
     * 任务模式：1或签 2会签
     */
    private Integer taskMode;
    /**
     * 要求角色编码
     */
    private String requiredRoleKey;
    /**
     * 组织范围：DEPT 科室 / GLOBAL 全局
     */
    private String orgScope;
    /**
     * 组织ID（科室ID或全局机构ID）
     */
    private Long orgId;
    /**
     * 组织名称
     */
    private String orgName;
    /**
     * 审批人ID
     */
    private Long assigneeId;
    /**
     * 审批人姓名
     */
    private String assigneeName;
    /**
     * 任务状态：0待处理 1已通过 2已驳回 3已失效
     */
    private Integer status;
    /**
     * 任务状态中文名
     */
    private String statusLabel;
    /**
     * 审批时间
     */
    private Date actTime;
    /**
     * 审批意见
     */
    private String comment;
    /**
     * 创建时间
     */
    private Date createTime;
}
