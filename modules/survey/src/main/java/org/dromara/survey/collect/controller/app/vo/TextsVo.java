package org.dromara.survey.collect.controller.app.vo;

import lombok.Data;
import org.dromara.survey.survey.controller.web.vo.SurveyTextVo;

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
    private Integer lang;
    private List<SurveyTextVo> texts;
}
