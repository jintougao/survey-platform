package org.dromara.survey.engine.rule;

import com.fasterxml.jackson.databind.JsonNode;
import org.dromara.survey.engine.logic.EffectiveFlags;
import org.dromara.survey.engine.logic.LogicQuestion;
import org.dromara.survey.engine.param.ParamContext;
import org.dromara.survey.engine.param.ParamContextSupport;
import org.dromara.survey.engine.question.AnswerValue;
import org.dromara.survey.engine.question.EngineJson;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 受限条件规则引擎（rule_json 求值，单实现）
 * <p>
 * 见《问卷题目架构设计》§5.10：按 question_no 升序单次遍历；参数隐藏题答案剔除；
 * 比较型 op 对未作答一律 false，empty → true，notEmpty → false；
 * 有效必答 = 可见 && 运行时选项池非空 &&（基础 required 被 required 规则覆盖）。
 * </p>
 */
public final class RuleEngine {

    /**
     * 私有构造，工具类禁止实例化
     */
    private RuleEngine() {
    }

    /**
     * 求值有效可见/必答标记
     *
     * @param questions    题目（按 questionNo 升序；内部会再次排序）
     * @param answersByNo  当前答案（不会修改入参）
     * @param paramCtx     外部参数上下文
     * @param optionPool   运行时选项池（可空；含某题且为空集合时该题豁免必答）
     * @return 题目ID → 有效状态
     */
    public static Map<Long, EffectiveFlags> evaluate(List<LogicQuestion> questions,
                                                     Map<Integer, AnswerValue> answersByNo,
                                                     ParamContext paramCtx,
                                                     Map<Integer, List<String>> optionPool) {
        Map<Long, EffectiveFlags> flags = new LinkedHashMap<>();
        if (questions == null || questions.isEmpty()) {
            return flags;
        }
        List<LogicQuestion> sorted = new ArrayList<>(questions);
        sorted.sort(Comparator.comparingInt(LogicQuestion::questionNo));
        Map<Integer, LogicQuestion> byNo = new HashMap<>();
        for (LogicQuestion question : sorted) {
            byNo.put(question.questionNo(), question);
        }
        Map<Integer, AnswerValue> answers = answersByNo == null ? new HashMap<>() : new HashMap<>(answersByNo);
        for (LogicQuestion question : sorted) {
            JsonNode rule = EngineJson.parse(question.ruleJson());
            boolean visible = true;
            JsonNode visibleCondition = rule.isObject() ? rule.get("visible") : null;
            if (visibleCondition != null && !visibleCondition.isNull()) {
                visible = evalCondition(visibleCondition, answers, byNo, paramCtx);
            }
            if (!visible) {
                answers.remove(question.questionNo());
                flags.put(question.id(), new EffectiveFlags(false, false));
                continue;
            }
            boolean required = question.required();
            JsonNode requiredCondition = rule.isObject() ? rule.get("required") : null;
            if (requiredCondition != null && !requiredCondition.isNull()) {
                required = evalCondition(requiredCondition, answers, byNo, paramCtx);
            }
            if (optionPool != null && optionPool.containsKey(question.questionNo())) {
                List<String> pool = optionPool.get(question.questionNo());
                if (pool == null || pool.isEmpty()) {
                    required = false;
                }
            }
            flags.put(question.id(), new EffectiveFlags(true, required));
        }
        return flags;
    }

    /**
     * 条件求值（对外暴露供选项级 visibleRule 等复用；仅 param.* 语义）
     */
    public static boolean evalCondition(JsonNode condition, Map<Integer, AnswerValue> answersByNo,
                                        Map<Integer, LogicQuestion> byNo, ParamContext paramCtx) {
        if (condition == null || !condition.isObject()) {
            return false;
        }
        JsonNode conditions = condition.get("conditions");
        if (conditions != null && conditions.isArray()) {
            String logicOp = EngineJson.text(condition, "op");
            boolean or = "OR".equalsIgnoreCase(logicOp);
            boolean result = !or;
            for (JsonNode child : conditions) {
                boolean value = evalCondition(child, answersByNo, byNo, paramCtx);
                if (or) {
                    result = result || value;
                    if (result) {
                        break;
                    }
                } else {
                    result = result && value;
                    if (!result) {
                        break;
                    }
                }
            }
            return result;
        }
        String field = EngineJson.text(condition, "field");
        String opCode = EngineJson.text(condition, "op");
        JsonNode valueNode = condition.get("value");
        if (field == null || opCode == null) {
            return false;
        }
        RuleOp op = RuleOp.of(opCode);
        if (field.startsWith("param.")) {
            return evalParam(field.substring(6), op, valueNode, paramCtx);
        }
        if (field.startsWith("qno.")) {
            int no;
            try {
                no = Integer.parseInt(field.substring(4));
            } catch (NumberFormatException e) {
                return false;
            }
            AnswerValue answer = answersByNo == null ? null : answersByNo.get(no);
            LogicQuestion question = byNo == null ? null : byNo.get(no);
            return evalQuestion(question, answer, op, valueNode);
        }
        return false;
    }

    /**
     * 选项级 visibleRule 求值（仅 param.*）
     */
    public static boolean evalParamOnly(JsonNode condition, ParamContext paramCtx) {
        if (condition == null || condition.isNull() || condition.isMissingNode()) {
            return true;
        }
        return evalCondition(condition, null, null, paramCtx);
    }

    /**
     * 求值参数条件（判空、相等、包含与数值比较等）
     */
    private static boolean evalParam(String name, RuleOp op, JsonNode valueNode, ParamContext ctx) {
        String actual = ParamContextSupport.value(ctx, name);
        switch (op) {
            case EMPTY:
                return actual == null || actual.isBlank();
            case NOT_EMPTY:
                return actual != null && !actual.isBlank();
            case EQ:
                return actual != null && actual.equals(valueText(valueNode));
            case NE:
                return actual == null || !actual.equals(valueText(valueNode));
            case IN:
                return actual != null && valueList(valueNode).contains(actual);
            case NOT_IN:
                return actual == null || !valueList(valueNode).contains(actual);
            case GT: {
                Integer c = compareParam(actual, valueNode);
                return c != null && c > 0;
            }
            case GTE: {
                Integer c = compareParam(actual, valueNode);
                return c != null && c >= 0;
            }
            case LT: {
                Integer c = compareParam(actual, valueNode);
                return c != null && c < 0;
            }
            default: {
                Integer c = compareParam(actual, valueNode);
                return c != null && c <= 0;
            }
        }
    }

    /**
     * 比较参数实际值与规则值（数值比较返回 -1/0/1，非法返回 null）
     */
    private static Integer compareParam(String actual, JsonNode valueNode) {
        if (actual == null || valueNode == null || valueNode.isNull()) {
            return null;
        }
        try {
            BigDecimal left = new BigDecimal(actual.trim());
            BigDecimal right = new BigDecimal(valueNode.asText().trim());
            return left.compareTo(right);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 求值题目条件（按题型提取作答值与规则值比较）
     */
    private static boolean evalQuestion(LogicQuestion question, AnswerValue answer, RuleOp op, JsonNode valueNode) {
        if (op == RuleOp.EMPTY) {
            return isEmptyAnswer(answer);
        }
        if (op == RuleOp.NOT_EMPTY) {
            return !isEmptyAnswer(answer);
        }
        if (isEmptyAnswer(answer)) {
            return false;
        }
        int type = question == null ? -1 : question.questionType();
        switch (type) {
            case 0, 4 -> {
                List<String> keys = EngineJson.optionKeys(answer.options());
                String key = keys.isEmpty() ? null : keys.get(0);
                return switch (op) {
                    case EQ -> key != null && key.equals(valueText(valueNode));
                    case NE -> key == null || !key.equals(valueText(valueNode));
                    case IN -> key != null && valueList(valueNode).contains(key);
                    case NOT_IN -> key == null || !valueList(valueNode).contains(key);
                    default -> false;
                };
            }
            case 1 -> {
                List<String> keys = EngineJson.optionKeys(answer.options());
                return switch (op) {
                    case EQ -> keys.contains(valueText(valueNode));
                    case NE -> !keys.contains(valueText(valueNode));
                    case IN -> valueList(valueNode).stream().anyMatch(keys::contains);
                    case NOT_IN -> valueList(valueNode).stream().noneMatch(keys::contains);
                    default -> false;
                };
            }
            case 2 -> {
                BigDecimal actual = answer.rating();
                if (actual == null) {
                    return false;
                }
                return switch (op) {
                    case EQ -> valueDecimal(valueNode) != null && actual.compareTo(valueDecimal(valueNode)) == 0;
                    case NE -> valueDecimal(valueNode) == null || actual.compareTo(valueDecimal(valueNode)) != 0;
                    case IN -> valueDecimals(valueNode).stream().anyMatch(v -> actual.compareTo(v) == 0);
                    case NOT_IN -> valueDecimals(valueNode).stream().noneMatch(v -> actual.compareTo(v) == 0);
                    case GT -> valueDecimal(valueNode) != null && actual.compareTo(valueDecimal(valueNode)) > 0;
                    case GTE -> valueDecimal(valueNode) != null && actual.compareTo(valueDecimal(valueNode)) >= 0;
                    case LT -> valueDecimal(valueNode) != null && actual.compareTo(valueDecimal(valueNode)) < 0;
                    case LTE -> valueDecimal(valueNode) != null && actual.compareTo(valueDecimal(valueNode)) <= 0;
                    default -> false;
                };
            }
            case 3, 5 -> {
                String text = answer.text();
                if (text == null) {
                    return false;
                }
                return switch (op) {
                    case EQ -> text.equals(valueText(valueNode));
                    case NE -> !text.equals(valueText(valueNode));
                    case IN -> valueList(valueNode).contains(text);
                    case NOT_IN -> !valueList(valueNode).contains(text);
                    default -> false;
                };
            }
            default -> {
                return false;
            }
        }
    }

    /**
     * 判断作答是否为空
     */
    private static boolean isEmptyAnswer(AnswerValue answer) {
        if (answer == null) {
            return true;
        }
        if (answer.rating() != null) {
            return false;
        }
        if (answer.text() != null && !answer.text().isBlank()) {
            return false;
        }
        if (answer.options() != null && !answer.options().isBlank()) {
            String options = answer.options().trim();
            if (!"[]".equals(options) && !"{}".equals(options) && !"null".equals(options)) {
                return false;
            }
        }
        if (answer.json() != null && !answer.json().isBlank()) {
            String json = answer.json().trim();
            return "[]".equals(json) || "{}".equals(json) || "null".equals(json);
        }
        return true;
    }

    /**
     * 读取规则值节点的文本形式
     */
    private static String valueText(JsonNode valueNode) {
        if (valueNode == null || valueNode.isNull()) {
            return null;
        }
        return valueNode.isValueNode() ? valueNode.asText() : valueNode.toString();
    }

    /**
     * 读取规则值节点的字符串列表
     */
    private static List<String> valueList(JsonNode valueNode) {
        List<String> list = new ArrayList<>();
        if (valueNode == null || valueNode.isNull()) {
            return list;
        }
        if (valueNode.isArray()) {
            for (JsonNode item : valueNode) {
                if (item.isValueNode()) {
                    list.add(item.asText());
                }
            }
        } else if (valueNode.isValueNode()) {
            list.add(valueNode.asText());
        }
        return list;
    }

    /**
     * 读取规则值节点的数值形式
     */
    private static BigDecimal valueDecimal(JsonNode valueNode) {
        if (valueNode == null || valueNode.isNull()) {
            return null;
        }
        if (valueNode.isNumber()) {
            return valueNode.decimalValue();
        }
        try {
            return new BigDecimal(valueNode.asText().trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 读取规则值节点的数值列表
     */
    private static List<BigDecimal> valueDecimals(JsonNode valueNode) {
        List<BigDecimal> list = new ArrayList<>();
        if (valueNode == null || valueNode.isNull()) {
            return list;
        }
        if (valueNode.isArray()) {
            for (JsonNode item : valueNode) {
                BigDecimal value = valueDecimal(item);
                if (value != null) {
                    list.add(value);
                }
            }
        } else {
            BigDecimal value = valueDecimal(valueNode);
            if (value != null) {
                list.add(value);
            }
        }
        return list;
    }
}
