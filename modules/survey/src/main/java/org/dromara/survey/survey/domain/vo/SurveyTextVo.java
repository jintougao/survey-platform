package org.dromara.survey.survey.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.survey.survey.domain.dto.SurveyTextDto;

import java.io.Serial;
import java.io.Serializable;

/**
 * 问卷文本 VO
 */
@Data
@AutoMapper(target = SurveyTextDto.class)
public class SurveyTextVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 文案归属：1问卷标题 2问卷说明 6提示语 7按钮/界面文案 8结束页文案
     */
    private Integer bizType;
    /**
     * 业务对象ID：1/2=问卷ID；6=版本题目ID；7/8=版本ID
     */
    private Long bizId;
    /**
     * 选项key（收窄后统一为空）
     */
    private String optionKey;
    /**
     * 字段名：title / description / reminder_text / submit / thanks_text ...
     */
    private String field;
    /**
     * 语言类型枚举
     */
    private Integer lang;
    /**
     * 翻译文本
     */
    private String text;
    /**
     * 翻译状态：0待翻译 1机器初稿 2人工确认
     */
    private Integer translateStatus;
}
