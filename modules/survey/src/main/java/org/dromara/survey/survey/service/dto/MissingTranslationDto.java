package org.dromara.survey.survey.service.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 缺失译文明细
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MissingTranslationDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long questionId;
    private Integer questionNo;
    private String questionTitle;
    private String field;
    private String optionKey;
    private Integer lang;
}
