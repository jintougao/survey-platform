package org.dromara.survey.engine.question.handler;

import com.fasterxml.jackson.databind.JsonNode;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.survey.engine.question.AnswerKind;
import org.dromara.survey.engine.question.AnswerRenderVo;
import org.dromara.survey.engine.question.AnswerValue;
import org.dromara.survey.engine.question.EngineJson;
import org.dromara.survey.engine.question.QuestionHandler;
import org.dromara.survey.engine.question.QuestionMeta;
import org.dromara.survey.engine.question.QuestionPayload;
import org.dromara.survey.engine.question.QuestionStatVo;
import org.dromara.survey.engine.question.QuestionSupport;
import org.dromara.survey.engine.question.RenderContext;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 题型 6：多空填空（options_schema 描述各子空）
 * <p>答案 JSON：[{"subKey":"name","value":"张三"}]；见 §5.1.2 / §5.5。</p>
 */
@Component
public class MultiBlankHandler implements QuestionHandler {

    private static final Set<String> TYPES = Set.of("text", "number", "phone", "email");
    private static final Pattern PHONE = Pattern.compile("^1[3-9]\\d{9}$");
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private record Blank(String subKey, String label, String type, int maxLength, boolean required) {
    }

    /**
     * 题型枚举值
     */
    @Override
    public int type() {
        return 6;
    }

    /**
     * 题型元信息
     */
    @Override
    public QuestionMeta meta() {
        return new QuestionMeta(6, "MULTI_BLANK", "多空填空", AnswerKind.JSON, true);
    }

    /**
     * 保存题目时的定义校验
     */
    @Override
    public void validateDefinition(QuestionPayload payload) {
        if (!QuestionSupport.isBlank(payload.options())) {
            throw new ServiceException("多空填空题不支持选项");
        }
        if (payload.textMaxLength() != null) {
            throw new ServiceException("多空填空题不支持 textMaxLength");
        }
        blanks(payload);
    }

    /**
     * 提交答卷时的答案校验
     */
    @Override
    public void validateAnswer(QuestionPayload payload, AnswerValue answer) {
        List<Blank> blanks = blanks(payload);
        JsonNode node = answer == null ? null : EngineJson.parse(answer.json());
        boolean empty = node == null || !node.isArray() || node.isEmpty();
        if (empty) {
            QuestionSupport.requireAnswered(payload, false, "请填写答案");
            return;
        }
        Map<String, String> values = new LinkedHashMap<>();
        for (JsonNode item : node) {
            if (!item.isObject()) {
                throw new ServiceException("多空填空答案格式非法");
            }
            String subKey = EngineJson.text(item, "subKey");
            if (subKey == null || subKey.isBlank()) {
                throw new ServiceException("多空填空答案缺少 subKey");
            }
            JsonNode valueNode = item.get("value");
            String value;
            if (valueNode == null || valueNode.isNull()) {
                value = "";
            } else if (valueNode.isValueNode()) {
                value = valueNode.asText();
            } else {
                throw new ServiceException("多空填空答案值类型非法: " + subKey);
            }
            if (values.containsKey(subKey)) {
                throw new ServiceException("多空填空答案重复: " + subKey);
            }
            values.put(subKey, value);
        }
        Map<String, Blank> blankMap = new LinkedHashMap<>();
        for (Blank blank : blanks) {
            blankMap.put(blank.subKey(), blank);
        }
        for (String subKey : values.keySet()) {
            if (!blankMap.containsKey(subKey)) {
                throw new ServiceException("不支持的填空项: " + subKey);
            }
        }
        for (Blank blank : blanks) {
            String value = values.get(blank.subKey());
            if (value == null || value.isBlank()) {
                if (blank.required()) {
                    throw new ServiceException("请填写" + blank.label());
                }
                continue;
            }
            validateValue(blank, value.trim());
        }
    }

    /**
     * 统计
     */
    @Override
    public QuestionStatVo stat(QuestionPayload payload, List<AnswerValue> answers) {
        long answered = 0;
        if (answers != null) {
            for (AnswerValue answer : answers) {
                if (answer == null || QuestionSupport.isBlank(answer.json())) {
                    continue;
                }
                JsonNode node = EngineJson.parse(answer.json());
                if (node.isArray() && !node.isEmpty()) {
                    answered++;
                }
            }
        }
        QuestionStatVo vo = new QuestionStatVo();
        vo.setQuestionType(6);
        vo.setAnsweredCount(answered);
        vo.setMultiBlankStats(new ArrayList<>());
        return vo;
    }

    /**
     * 回显
     */
    @Override
    public AnswerRenderVo render(QuestionPayload payload, AnswerValue answer, RenderContext ctx) {
        AnswerRenderVo vo = new AnswerRenderVo();
        List<Blank> blanks = blanks(payload);
        Map<String, String> values = new LinkedHashMap<>();
        JsonNode node = answer == null ? null : EngineJson.parse(answer.json());
        if (node != null && node.isArray()) {
            for (JsonNode item : node) {
                String subKey = EngineJson.text(item, "subKey");
                JsonNode valueNode = item.get("value");
                if (subKey != null) {
                    values.put(subKey, valueNode == null || valueNode.isNull() ? "" : valueNode.asText());
                }
            }
        }
        List<String> parts = new ArrayList<>();
        Map<String, Object> data = new LinkedHashMap<>();
        for (Blank blank : blanks) {
            String value = values.get(blank.subKey());
            if (value != null && !value.isBlank()) {
                parts.add(blank.label() + "：" + value);
                data.put(blank.subKey(), value);
            }
        }
        vo.setDisplayText(String.join("；", parts));
        vo.setData(data);
        return vo;
    }

    /**
     * 解析并校验多空填空题的填空项定义
     */
    private List<Blank> blanks(QuestionPayload payload) {
        JsonNode schema = EngineJson.parse(payload.optionsSchema());
        if (!schema.isArray() || schema.isEmpty()) {
            throw new ServiceException("多空填空题必须配置 optionsSchema");
        }
        List<Blank> list = new ArrayList<>();
        Set<String> keys = new LinkedHashSet<>();
        for (JsonNode item : schema) {
            if (!item.isObject()) {
                throw new ServiceException("多空填空 schema 格式非法");
            }
            String subKey = EngineJson.text(item, "subKey");
            if (subKey == null || subKey.isBlank()) {
                throw new ServiceException("多空填空 subKey 不能为空");
            }
            subKey = subKey.trim();
            if (!keys.add(subKey)) {
                throw new ServiceException("多空填空 subKey 重复: " + subKey);
            }
            String type = EngineJson.text(item, "type");
            if (type == null || type.isBlank()) {
                type = "text";
            }
            if (!TYPES.contains(type)) {
                throw new ServiceException("多空填空类型非法: " + type);
            }
            int maxLength = 200;
            if (item.has("maxLength") && !item.get("maxLength").isNull()) {
                if (!item.get("maxLength").isNumber()) {
                    throw new ServiceException("多空填空 maxLength 非法");
                }
                maxLength = item.get("maxLength").asInt();
            }
            if (maxLength < 1 || maxLength > 2000) {
                throw new ServiceException("多空填空长度须在1~2000之间");
            }
            String label = EngineJson.text(item, "label");
            boolean required = item.has("required") && item.get("required").asBoolean(false);
            list.add(new Blank(subKey, label == null || label.isBlank() ? subKey : label, type, maxLength, required));
        }
        return list;
    }

    /**
     * 校验单个填空项的作答值（长度与类型）
     */
    private void validateValue(Blank blank, String value) {
        if (value.length() > blank.maxLength()) {
            throw new ServiceException("填空项长度超出限制: " + blank.subKey());
        }
        switch (blank.type()) {
            case "number" -> {
                try {
                    new BigDecimal(value);
                } catch (NumberFormatException e) {
                    throw new ServiceException("填空项必须为数字: " + blank.subKey());
                }
            }
            case "phone" -> {
                if (!PHONE.matcher(value).matches()) {
                    throw new ServiceException("手机号格式不正确: " + blank.subKey());
                }
            }
            case "email" -> {
                if (!EMAIL.matcher(value).matches()) {
                    throw new ServiceException("邮箱格式不正确: " + blank.subKey());
                }
            }
            default -> {
                // text
            }
        }
    }
}
