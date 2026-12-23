package org.dromara.survey.collect.domain.vo;

import lombok.Data;
import org.dromara.survey.survey.domain.vo.SurveyTextVo;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 增量文本 VO
 */
@Data
public class TextsVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 语言类型枚举
     */
    private Integer lang;
    /**
     * 多语言文本列表
     */
    private List<SurveyTextVo> texts;
}
