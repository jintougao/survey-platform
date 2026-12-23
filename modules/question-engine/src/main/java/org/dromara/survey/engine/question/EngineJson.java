package org.dromara.survey.engine.question;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.MissingNode;
import org.dromara.common.core.exception.ServiceException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 引擎内部 JSON / 文本解析工具（无状态）
 */
public final class EngineJson {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    /**
     * 私有构造，工具类禁止实例化
     */
    private EngineJson() {
    }

    /**
     * 解析 JSON；空串返回 MissingNode，格式非法抛业务异常
     */
    public static JsonNode parse(String json) {
        if (json == null || json.isBlank()) {
            return MissingNode.getInstance();
        }
        try {
            return MAPPER.readTree(json);
        } catch (JsonProcessingException e) {
            throw new ServiceException("JSON 解析失败: " + e.getOriginalMessage());
        }
    }

    /**
     * 解析答案选项键：支持 JSON 数组字符串（["A","B"]）或逗号分隔（A,B）
     */
    public static List<String> optionKeys(String options) {
        List<String> keys = new ArrayList<>();
        if (options == null || options.isBlank()) {
            return keys;
        }
        String trimmed = options.trim();
        if (trimmed.startsWith("[")) {
            JsonNode node = parse(trimmed);
            if (!node.isArray()) {
                throw new ServiceException("选项答案格式非法");
            }
            for (JsonNode item : node) {
                String key = item.isObject() ? text(item, "key") : item.asText(null);
                if (key != null && !key.isBlank()) {
                    keys.add(key.trim());
                }
            }
            return keys;
        }
        for (String part : trimmed.split(",")) {
            if (!part.isBlank()) {
                keys.add(part.trim());
            }
        }
        return keys;
    }

    /**
     * 读取 JSON 对象的文本字段
     */
    public static String text(JsonNode node, String field) {
        if (node == null || !node.has(field) || node.get(field).isNull()) {
            return null;
        }
        return node.get(field).asText();
    }

    /**
     * 读取 JSON 对象的数值字段并转为 BigDecimal
     */
    public static BigDecimal decimal(JsonNode node, String field) {
        JsonNode value = node == null ? null : node.get(field);
        if (value == null || value.isNull() || !value.isNumber()) {
            return null;
        }
        return value.decimalValue();
    }

    /**
     * 校验选项键格式（1-32 位字母、数字、下划线或短横线）
     */
    public static boolean isValidKey(String key) {
        return key != null && key.matches("[A-Za-z0-9_\\-]{1,32}");
    }
}
