package org.dromara.survey.engine.question;

import com.fasterxml.jackson.databind.JsonNode;
import org.dromara.common.core.exception.ServiceException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 题型 handler 公共解析工具
 */
public final class QuestionSupport {

    /**
     * 私有构造，工具类禁止实例化
     */
    private QuestionSupport() {
    }

    /**
     * 解析选项 JSON 为选项列表并校验 key/label
     *
     * @param optionsJson 选项 JSON（数组）
     * @param allowScore  是否允许/要求 score 字段（评分选项量表、矩阵列）
     * @param requireScore 是否每项必须带数值 score
     */
    public static List<OptionItem> parseOptions(String optionsJson, boolean allowScore, boolean requireScore) {
        JsonNode node = EngineJson.parse(optionsJson);
        if (!node.isArray()) {
            throw new ServiceException("选项格式非法，必须为数组");
        }
        List<OptionItem> items = new ArrayList<>();
        Set<String> keys = new HashSet<>();
        for (JsonNode opt : node) {
            if (!opt.isObject()) {
                throw new ServiceException("选项格式非法");
            }
            String key = EngineJson.text(opt, "key");
            if (key == null || key.isBlank()) {
                throw new ServiceException("选项 key 不能为空");
            }
            key = key.trim();
            if (!EngineJson.isValidKey(key)) {
                throw new ServiceException("选项 key 非法: " + key);
            }
            if (!keys.add(key)) {
                throw new ServiceException("选项 key 重复: " + key);
            }
            String label = EngineJson.text(opt, "label");
            if (label == null || label.isBlank()) {
                throw new ServiceException("选项文案不能为空");
            }
            BigDecimal score = null;
            if (allowScore && opt.has("score") && !opt.get("score").isNull()) {
                if (!opt.get("score").isNumber()) {
                    throw new ServiceException("评分选项分值无效");
                }
                score = opt.get("score").decimalValue();
            }
            if (requireScore && score == null) {
                throw new ServiceException("评分选项分值无效");
            }
            items.add(new OptionItem(key, label, score, opt.has("visibleRule") ? opt.get("visibleRule") : null));
        }
        return items;
    }

    /**
     * 将选项列表按 key 建立索引
     */
    public static Map<String, OptionItem> indexByKey(List<OptionItem> items) {
        Map<String, OptionItem> map = new LinkedHashMap<>();
        for (OptionItem item : items) {
            map.put(item.key(), item);
        }
        return map;
    }

    /**
     * 判断字符串是否为空或空白
     */
    public static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    /**
     * 必答校验
     */
    public static void requireAnswered(QuestionPayload payload, boolean answered, String message) {
        if (!answered && payload.required()) {
            throw new ServiceException(message);
        }
    }

    /**
     * 数值转展示文本（去掉无意义的尾随 0）
     */
    public static String plain(BigDecimal value) {
        if (value == null) {
            return "";
        }
        return value.stripTrailingZeros().toPlainString();
    }
}
