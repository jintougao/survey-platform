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
    /**
     * 答卷头信息
     */
    private AnswerVo answer;
    /**
     * 各题作答回显列表
     */
    private List<AnswerRenderItemVo> items;
}
