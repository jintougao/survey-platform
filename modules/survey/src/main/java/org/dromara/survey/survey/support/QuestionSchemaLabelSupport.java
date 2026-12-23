package org.dromara.survey.survey.support;

import com.fasterxml.jackson.databind.JsonNode;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.survey.support.utils.JsonSupport;
import org.dromara.survey.survey.domain.Question;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 题目 options_schema 内可本地化文案键推导（《问卷题目架构设计》§3.5.3 / §5.12）
 * <p>handler 声明的 schema_label 键：评分 labels 键、多空 subKey、矩阵 rows[].key / cols[].key。</p>
 */
public final class QuestionSchemaLabelSupport {

    /**
     * 私有构造，工具类禁止实例化
     */
    private QuestionSchemaLabelSupport() {
    }

    /**
     * 推导题型 schema 中需要提供译文的文案键集合
     */
    public static Set<String> schemaLabelKeys(Question question) {
        if (question == null) {
            return new LinkedHashSet<>();
        }
        return schemaLabelKeys(question.getQuestionType(), question.getOptionsSchema());
    }

    /**
     * 推导题型 schema 中需要提供译文的文案键集合（按题型与契约 JSON）
     */
    public static Set<String> schemaLabelKeys(Integer questionType, String optionsSchema) {
        Set<String> keys = new LinkedHashSet<>();
        if (questionType == null || StringUtils.isBlank(optionsSchema)) {
            return keys;
        }
        JsonNode schema = JsonSupport.parse(optionsSchema);
        if (schema == null) {
            return keys;
        }
        switch (questionType) {
            case 2 -> {
                // 评分题数值量表 labels（如 {"1":"很不满意","5":"很满意"}）
                JsonNode labels = schema.get("labels");
                if (labels != null && labels.isObject()) {
                    labels.fieldNames().forEachRemaining(keys::add);
                }
            }
            case 6 -> {
                // 多空填空：每个带 label 的子空 subKey
                if (schema.isArray()) {
                    for (JsonNode item : schema) {
                        if (item != null && item.isObject() && StringUtils.isNotBlank(text(item, "subKey"))
                            && StringUtils.isNotBlank(text(item, "label"))) {
                            keys.add(text(item, "subKey"));
                        }
                    }
                }
            }
            case 7 -> {
                // 矩阵题：带 label 的行/列 key
                addKeyedLabels(keys, schema.get("rows"));
                addKeyedLabels(keys, schema.get("cols"));
            }
            default -> {
                // 其它题型暂未声明 schema_label 文案键
            }
        }
        return keys;
    }

    /**
     * 收集数组结构中带 key/label 的文案键
     */
    private static void addKeyedLabels(Set<String> keys, JsonNode array) {
        if (array == null || !array.isArray()) {
            return;
        }
        for (JsonNode item : array) {
            if (item != null && item.isObject() && StringUtils.isNotBlank(text(item, "key"))
                && StringUtils.isNotBlank(text(item, "label"))) {
                keys.add(text(item, "key"));
            }
        }
    }

    /**
     * 读取 JSON 对象的文本字段，缺失或 null 时返回 null
     */
    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }
}
