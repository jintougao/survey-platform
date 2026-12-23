package org.dromara.survey.survey.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 审批任务/记录查询 VO（入参）
 */
@Data
public class ApprovalTaskQueryVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 查询范围：todo 待办（默认）/ done 已办 / all 所有审批记录
     */
    private String scope;

    /**
     * 关键字：问卷名称 / 审批号 / 提交人 任一模糊匹配
     */
    private String keyword;

    /**
     * 提交人所属部门ID（筛选）
     */
    private Long deptId;

    /**
     * 提交人所属部门名称（模糊）
     */
    private String deptName;

    /**
     * 提交人用户ID（精确）
     */
    private Long submitterId;

    /**
     * 提交人姓名（模糊）
     */
    private String submitterName;

    /**
     * 审批提交时间-起（含）
     */
    private Date submitTimeStart;

    /**
     * 审批提交时间-止（含）
     */
    private Date submitTimeEnd;

    /**
     * 任务处理时间-起（含，仅待办/已办范围生效）
     */
    private Date actTimeStart;

    /**
     * 任务处理时间-止（含，仅待办/已办范围生效）
     */
    private Date actTimeEnd;

    /**
     * 审批状态：0审批中 1已通过 2已驳回 3已撤销
     */
    private Integer status;
}
