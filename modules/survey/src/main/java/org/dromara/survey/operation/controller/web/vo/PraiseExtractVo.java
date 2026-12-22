package org.dromara.survey.operation.controller.web.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

@Data
public class PraiseExtractVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private String targetDeptName;
    private String targetPerson;
    private String occurTime;
    private String summary;
    private Integer praiseType;
    private Integer aiExtracted;
}
