package org.dromara.survey.collect.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 答卷详情 VO
 */
@Data
public class AnswerDetailVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private AnswerVo answer;
    private List<AnswerRenderItemVo> items;
}
