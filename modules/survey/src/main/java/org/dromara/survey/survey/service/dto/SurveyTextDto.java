package org.dromara.survey.survey.service.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 问卷文本统一视图 DTO（bizType 1..8）
 */
@Data
public class SurveyTextDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Integer bizType;
    private Long bizId;
    private String optionKey;
    private String field;
    private Integer lang;
    private String text;
    private Integer translateStatus;
}
