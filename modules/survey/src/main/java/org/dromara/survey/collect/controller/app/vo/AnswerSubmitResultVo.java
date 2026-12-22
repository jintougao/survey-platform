package org.dromara.survey.collect.controller.app.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

@Data
public class AnswerSubmitResultVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long answerId;
    private Integer revision;
    private Date submitTime;
}
