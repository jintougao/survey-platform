package org.dromara.survey.survey.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

@Data
public class ApprovalVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 审批实例ID
     */
    private Long id;
    /**
     * 问卷ID
     */
    private Long surveyId;
    /**
     * 问卷版本ID
     */
    private Long versionId;
    /**
     * 版本号
     */
    private Integer versionNo;
    /**
     * 审批标题（版本标题快照）
     */
    private String title;
    /**
     * 审批状态：0审批中 1已通过 2已驳回 3已撤销
     */
    private Integer status;
    /**
     * 审批状态中文名
     */
    private String statusLabel;
    /**
     * 审批流快照 JSON
     */
    private String flowSnapshot;
    /**
     * 当前审批层级
     */
    private Integer currentLevel;
    /**
     * 审批总层级数
     */
    private Integer totalLevels;
    /**
     * 提交人所属机构ID
     */
    private Long orgId;
    /**
     * 提交人所属机构名称
     */
    private String orgName;
    /**
     * 提交人ID
     */
    private Long submitterId;
    /**
     * 提交人姓名
     */
    private String submitterName;
    /**
     * 提交说明
     */
    private String submitNote;
    /**
     * 提交序号（同一版本多次提审递增）
     */
    private Integer submitSeq;
    /**
     * 提交时间
     */
    private Date submitTime;
    /**
     * 审批完成时间
     */
    private Date finishTime;
    /**
     * 创建时间
     */
    private Date createTime;
    /**
     * 分层审批任务列表
     */
    private List<ApprovalTaskVo> tasks;
}
