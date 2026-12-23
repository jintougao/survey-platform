package org.dromara.survey.survey.domain.vo;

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

    /**
     * 默认语言枚举：0简体中文 1繁体中文 2英文 3韩文 4日文
     */
    @NotNull(message = "默认语言不能为空")
    private Integer defaultLang;

    /**
     * 支持语言JSON整型数组:[0,1,2]（须含 default_lang） <p>DB 为 varchar/longtext JSON 串，经 JacksonTypeHandler 映射为 List&lt;Integer&gt;。</p>
     */
    @NotNull(message = "支持语言不能为空")
    private List<Integer> supportLangs;
}
