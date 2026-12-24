package org.dromara.survey.survey.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 审批数据统计查询 VO（入参）
 */
@Data
public class ApprovalStatQueryVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 创建时间-起（含，可空；任务按 survey_approval_task.create_time，审批实例按 survey_approval.create_time） */
    private Date createTimeStart;
    /** 创建时间-止（含，可空） */
    private Date createTimeEnd;
}
