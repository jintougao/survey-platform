package org.dromara.survey.engine.question;

import org.dromara.survey.engine.i18n.TextLocalizer;

import java.util.function.Function;

/**
 * 渲染上下文（供 handler.render 使用）
 *
 * @param lang           语言枚举码（SurveyLangEnum）
 * @param localizer      多语言钩子（默认实现由 survey 侧按 survey_question_text / survey_text 查表）
 * @param fileUrlSigner  文件下载 URL 签名钩子（文件题使用）
 */
public record RenderContext(int lang, TextLocalizer localizer, Function<Long, String> fileUrlSigner) {
}
