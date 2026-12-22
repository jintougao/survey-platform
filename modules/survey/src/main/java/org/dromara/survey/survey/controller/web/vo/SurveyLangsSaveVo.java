package org.dromara.survey.survey.controller.web.vo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 版本语言配置保存入参 VO
 */
@Data
public class SurveyLangsSaveVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "默认语言不能为空")
    private Integer defaultLang;

    @NotNull(message = "支持语言不能为空")
    private List<Integer> supportLangs;
}
