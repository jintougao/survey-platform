package org.dromara.survey.survey.controller.web.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Data
public class ApprovalSubmitResultVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long approvalId;
    private Integer versionStatus;
    private List<String> autoPassed;
}
