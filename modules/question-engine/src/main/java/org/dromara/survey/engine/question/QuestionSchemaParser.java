package org.dromara.survey.engine.question;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.MissingNode;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 题目契约（options_schema）解析器：按原文缓存解析结果，避免重复解析 longtext JSON
 * <p>形状由各题型 handler 自行解释（引擎不约定 options_schema 结构，§5.1.1）。</p>
 */
@Component
public class QuestionSchemaParser {

    private final ObjectMapper objectMapper;
    private final Map<String, JsonNode> cache = new ConcurrentHashMap<>();

    /**
     * 构造题型 schema 解析器
     */
    public QuestionSchemaParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * 解析契约 JSON；空串返回 MissingNode
     */
    public JsonNode parse(String schemaJson) {
        if (StringUtils.isBlank(schemaJson)) {
            return MissingNode.getInstance();
        }
        return cache.computeIfAbsent(schemaJson, json -> {
            try {
                return objectMapper.readTree(json);
            } catch (JsonProcessingException e) {
                throw new ServiceException("题目契约 JSON 解析失败: " + e.getOriginalMessage());
            }
        });
    }
}
