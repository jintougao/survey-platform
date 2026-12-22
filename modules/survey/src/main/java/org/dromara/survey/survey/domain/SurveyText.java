package org.dromara.survey.survey.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;

/**
 * 版本级文案多语言表 survey_text（随版本冻结）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_text")
public class SurveyText extends SurveyBaseEntity {

    /**
     * 主键ID
     */
    @TableId("id")
    private Long id;

    /**
     * 问卷ID（冗余）
     */
    private Long surveyId;

    /**
     * 版本ID
     */
    private Long versionId;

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
