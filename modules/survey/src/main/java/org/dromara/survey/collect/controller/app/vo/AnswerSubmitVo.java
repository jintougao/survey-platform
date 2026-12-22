package org.dromara.survey.collect.controller.app.vo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Data
public class AnswerSubmitVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private String linkNo;
    private Integer durationSeconds;
    private Integer submitLang;
    private Long visitDeptId;
    private String visitDeptName;
    private Integer visitType;
    private String bizKey;
    private String bizSerial;
    private String batchNo;
    private String deviceToken;
    @Valid
    @NotEmpty(message = "答卷内容不能为空")
    private List<AnswerItemVo> answers;
}
