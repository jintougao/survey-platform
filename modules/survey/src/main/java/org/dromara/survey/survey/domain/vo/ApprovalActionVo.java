package org.dromara.survey.survey.domain.vo;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 审批动作入参（同意/驳回）
 */
@Data
public class ApprovalActionVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 审批意见
     */
    @Size(max = 1000, message = "审批意见不能超过1000个字符")
    private String comment;
}
