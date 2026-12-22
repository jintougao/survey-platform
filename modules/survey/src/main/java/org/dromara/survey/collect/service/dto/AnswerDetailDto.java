package org.dromara.survey.collect.service.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 答卷详情 DTO（头 + 逐题回显）
 */
@Data
public class AnswerDetailDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private SurveyAnswerDto answer;
    private List<AnswerRenderItemDto> items;
}
