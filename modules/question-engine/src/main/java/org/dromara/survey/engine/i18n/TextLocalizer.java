package org.dromara.survey.engine.i18n;

/**
 * 文案本地化钩子（SPI）：引擎只声明"文案可本地化"，locale 协商与译文存储由 survey 侧实现
 * <p>见《问卷题目架构设计》§5.1.1 / §5.12；默认实现按 survey_question_text / survey_text 查表，
 * 回退链：lang → default_lang → 源语言原字段 / 内置文案。</p>
 */
@FunctionalInterface
public interface TextLocalizer {

    /**
     * 本地化文案
     *
     * @param lang     语言枚举码（SurveyLangEnum）
     * @param fallback 源语言兜底文案
     * @return 本地化后的文案（缺失时返回 fallback）
     */
    String localize(int lang, String fallback);
}
