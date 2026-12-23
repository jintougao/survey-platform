package org.dromara.survey.collect.domain.dto;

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
    /** 答卷头信息 */
    private SurveyAnswerDto answer;
    /** 各题作答回显列表 */
    private List<AnswerRenderItemDto> items;
}
