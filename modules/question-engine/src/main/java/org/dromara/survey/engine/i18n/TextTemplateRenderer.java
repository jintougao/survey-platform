package org.dromara.survey.engine.i18n;

import org.dromara.survey.engine.param.ParamContext;
import org.dromara.survey.engine.param.ParamContextSupport;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 文案占位符渲染：${param.xxx}（缺失参数替换为空串）
 * <p>见《问卷题目架构设计》§5.11。</p>
 */
public final class TextTemplateRenderer {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{param\\.([A-Za-z0-9_]+)}");

    private TextTemplateRenderer() {
    }

    public static String render(String text, ParamContext ctx) {
        if (text == null || text.indexOf("${param.") < 0) {
            return text;
        }
        Matcher matcher = PLACEHOLDER.matcher(text);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            String value = ParamContextSupport.value(ctx, matcher.group(1));
            matcher.appendReplacement(sb, Matcher.quoteReplacement(value == null ? "" : value));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }
}
