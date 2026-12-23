package org.dromara.survey.survey.domain.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 问卷文本统一视图 DTO（bizType 1..8）
 */
@Data
public class SurveyTextDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 1问卷标题 2问卷说明 6提示语(版本题目reminder_text) 7按钮/界面文案 8结束页文案(题目题干/标题/选项译文在question_text,接口层统一映射bizType=3/4/5) */
    private Integer bizType;
    /** 业务对象id:biz_type=1/2为问卷id;biz_type=6为版本题目id(survey_version_question.id);biz_type=7/8为版本id */
    private Long bizId;
    /** 选项key(本表收窄后非选项文本,统一为空) */
    private String optionKey;
    /** 字段名:title/description/reminder_text/submit/prev/next/progress/anonymous_tip/thanks_text/redirect_text... */
    private String field;
    /** 语言类型枚举:0简体中文 1繁体中文 2英文 3韩文 4日文（SurveyLangEnum） */
    private Integer lang;
    /** 翻译文本(富文本HTML照常XSS白名单过滤) */
    private String text;
    /** 翻译状态:0待翻译 1机器初稿 2人工确认(默认2;仅2且text非空下发C端;0/1二期预留) */
    private Integer translateStatus;
}
