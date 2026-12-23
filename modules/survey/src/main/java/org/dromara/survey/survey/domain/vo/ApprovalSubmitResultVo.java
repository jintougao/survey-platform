package org.dromara.survey.survey.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Data
public class ApprovalSubmitResultVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 审批实例ID
     */
    private Long approvalId;
    /**
     * 提交后的版本状态：1待审批 2已生效
     */
    private Integer versionStatus;
    /**
     * 自动通过层级的提示语列表
     */
    private List<String> autoPassed;
}
