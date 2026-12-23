package org.dromara.survey.support.utils;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.json.utils.JsonUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * JSON 字段转换辅助（实体字符串 ↔ 业务 JsonNode）
 */
public final class JsonSupport {

    /**
     * 私有构造，工具类禁止实例化
     */
    private JsonSupport() {
    }

    /**
     * JsonNode 转存储字符串；null / NullNode 返回 null
     */
    public static String toJson(JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return null;
        }
        return node.toString();
    }

    /**
     * 存储字符串转 JsonNode；空串返回 null
     */
    public static JsonNode parse(String json) {
        if (StringUtils.isBlank(json)) {
            return null;
        }
        try {
            ObjectMapper objectMapper = JsonUtils.getObjectMapper();
            return objectMapper.readTree(json);
        } catch (Exception e) {
            throw new ServiceException("JSON 格式非法");
        }
    }

    /**
     * 比较 JsonNode 与已存 JSON 字符串是否等价（忽略字段顺序与空白）
     */
    public static boolean jsonEquals(JsonNode node, String storedJson) {
        boolean nodeBlank = node == null || node.isNull() || node.isMissingNode();
        boolean storedBlank = StringUtils.isBlank(storedJson);
        if (nodeBlank || storedBlank) {
            return nodeBlank && storedBlank;
        }
        return node.equals(parse(storedJson));
    }

    /**
     * 解析 JSON 数组中的字符串元素（如选项 key 集合）
     */
    public static List<String> toStringList(String json) {
        if (StringUtils.isBlank(json)) {
            return new ArrayList<>();
        }
        JsonNode node = parse(json);
        List<String> result = new ArrayList<>();
        if (node != null && node.isArray()) {
            node.forEach(item -> {
                if (item != null && !item.isNull()) {
                    result.add(item.asText());
                }
            });
        }
        return result;
    }
}
