package org.dromara.survey.survey.controller.web.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 缺失译文明细 VO
 */
@Data
public class MissingTranslationVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long questionId;
    private Integer questionNo;
    private String questionTitle;
    private String field;
    private String optionKey;
    private Integer lang;
}
