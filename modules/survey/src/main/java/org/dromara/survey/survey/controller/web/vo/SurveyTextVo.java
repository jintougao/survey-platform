package org.dromara.survey.survey.controller.web.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.survey.survey.service.dto.SurveyTextDto;

import java.io.Serial;
import java.io.Serializable;

/**
 * 问卷文本 VO
 */
@Data
@AutoMapper(target = SurveyTextDto.class)
public class SurveyTextVo implements Serializable {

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
