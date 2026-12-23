package org.dromara.survey.survey.domain.vo;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 提交审批入参
 */
@Data
public class ApprovalSubmitVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 提交说明
     */
    @Size(max = 1000, message = "提交说明不能超过1000个字符")
    private String submitNote;
}
