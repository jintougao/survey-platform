package org.dromara.survey.collect.service.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 答卷提交 DTO
 */
@Data
public class AnswerSubmitDto implements Serializable {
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
    private List<AnswerItemDto> answers;
}
