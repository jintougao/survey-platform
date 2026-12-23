package org.dromara.survey.survey.support;

import com.fasterxml.jackson.databind.JsonNode;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.survey.engine.rule.RuleOp;
import org.dromara.survey.engine.question.QuestionType;

import java.util.Map;
import java.util.Set;

/**
 * 关系行 rule_json 定义期校验（《问卷题目架构设计》§5.10）
 * <ul>
 *     <li>顶层仅允许 visible / required，至少一个；</li>
 *     <li>条件组嵌套深度 ≤ 2，叶子总数 ≤ 20；</li>
 *     <li>visible 仅允许 param.*；required 允许 qno.*（必须引用更小题号且存在）与 param.*；</li>
 *     <li>结构化答案题型（6/7/8/9/10）仅允许 empty / notEmpty。</li>
 * </ul>
 */
public final class QuestionRuleJsonValidator {

    private static final Set<String> ALLOWED_PARAMS = Set.of("userType", "deptId", "deptName", "postId", "postName");
    private static final int MAX_DEPTH = 2;
    private static final int MAX_CONDITIONS = 20;

    /**
     * 私有构造，工具类禁止实例化
     */
    private QuestionRuleJsonValidator() {
    }

    /**
     * @param ruleJson   规则 JSON
     * @param currentNo  当前题 questionNo
     * @param typeByNo   同版本其他题 questionNo → 题型（仅需包含比当前题小的题）
     */
    public static void validate(JsonNode ruleJson, int currentNo, Map<Integer, Integer> typeByNo) {
        if (ruleJson == null || ruleJson.isNull() || ruleJson.isMissingNode()) {
            return;
        }
        if (!ruleJson.isObject()) {
            throw new ServiceException("条件规则 JSON 必须为对象");
        }
        ruleJson.fieldNames().forEachRemaining(name -> {
            if (!"visible".equals(name) && !"required".equals(name)) {
                throw new ServiceException("条件规则仅支持 visible / required");
            }
        });
        if (!ruleJson.has("visible") && !ruleJson.has("required")) {
            throw new ServiceException("条件规则至少需要 visible 或 required");
        }
        int[] leafCounter = {0};
        if (ruleJson.has("visible") && !ruleJson.get("visible").isNull()) {
            validateCondition(ruleJson.get("visible"), "visible", currentNo, typeByNo, 1, leafCounter);
        }
        if (ruleJson.has("required") && !ruleJson.get("required").isNull()) {
            validateCondition(ruleJson.get("required"), "required", currentNo, typeByNo, 1, leafCounter);
        }
    }

    /**
     * 递归校验条件节点（AND/OR 组合、嵌套深度与叶子数量上限）
     */
    private static void validateCondition(JsonNode node, String rootKey, int currentNo,
                                          Map<Integer, Integer> typeByNo, int depth, int[] leafCounter) {
        if (node == null || !node.isObject()) {
            throw new ServiceException("条件节点必须为对象");
        }
        if (node.has("conditions")) {
            String op = node.has("op") && !node.get("op").isNull() ? node.get("op").asText() : null;
            if (!"AND".equals(op) && !"OR".equals(op)) {
                throw new ServiceException("条件组逻辑连接符非法，仅支持 AND / OR");
            }
            if (depth > MAX_DEPTH) {
                throw new ServiceException("条件规则嵌套深度超过上限");
            }
            JsonNode conditions = node.get("conditions");
            if (conditions == null || !conditions.isArray() || conditions.isEmpty()) {
                throw new ServiceException("条件组 conditions 不能为空");
            }
            for (JsonNode child : conditions) {
                validateCondition(child, rootKey, currentNo, typeByNo, depth + 1, leafCounter);
            }
            return;
        }
        // 叶子
        if (++leafCounter[0] > MAX_CONDITIONS) {
            throw new ServiceException("条件规则叶子数超过上限");
        }
        String field = node.has("field") && !node.get("field").isNull() ? node.get("field").asText() : null;
        if (StringUtils.isBlank(field)) {
            throw new ServiceException("条件规则字段不能为空");
        }
        String opCode = node.has("op") && !node.get("op").isNull() ? node.get("op").asText() : null;
        if (StringUtils.isBlank(opCode)) {
            throw new ServiceException("条件规则操作符不能为空");
        }
        RuleOp op = RuleOp.of(opCode);
        if (op == RuleOp.IN || op == RuleOp.NOT_IN) {
            JsonNode value = node.get("value");
            if (value == null || !value.isArray()) {
                throw new ServiceException("操作符 " + opCode + " 的 value 必须为数组");
            }
        } else if (op != RuleOp.EMPTY && op != RuleOp.NOT_EMPTY) {
            if (!node.has("value") || node.get("value").isNull()) {
                throw new ServiceException("操作符 " + opCode + " 缺少 value");
            }
        }

        if (field.startsWith("qno.")) {
            if ("visible".equals(rootKey)) {
                throw new ServiceException("visible 仅支持参数条件（qno 已废弃，请使用题目关联规则）");
            }
            Integer refNo;
            try {
                refNo = Integer.valueOf(field.substring(4));
            } catch (NumberFormatException e) {
                throw new ServiceException("条件规则题号引用非法: " + field);
            }
            if (refNo >= currentNo) {
                throw new ServiceException("条件规则只能引用更小题号: " + field);
            }
            Integer refType = typeByNo.get(refNo);
            if (refType == null) {
                throw new ServiceException("条件规则引用的题目不存在: " + field);
            }
            if (refType >= QuestionType.MULTI_BLANK.getCode() && refType <= QuestionType.FILE.getCode()
                && op != RuleOp.EMPTY && op != RuleOp.NOT_EMPTY) {
                throw new ServiceException("结构化答案题型仅支持 empty / notEmpty");
            }
        } else if (field.startsWith("param.")) {
            String name = field.substring(6);
            if (!ALLOWED_PARAMS.contains(name)) {
                throw new ServiceException("不支持的参数名: " + name);
            }
        } else {
            throw new ServiceException("条件规则字段须以 qno. 或 param. 开头");
        }
    }
}
