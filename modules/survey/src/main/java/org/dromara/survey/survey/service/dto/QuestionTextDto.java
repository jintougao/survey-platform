package org.dromara.survey.survey.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.survey.survey.domain.QuestionText;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 题目库翻译 DTO
 */
@Data
@AutoMapper(target = QuestionText.class)
public class QuestionTextDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long questionId;
    private Integer lang;
    private String field;
    private String optionKey;
    private String text;
    private Integer translateStatus;
    private Long creator;
    private Date createTime;
    private Long updater;
    private Date updateTime;
}
