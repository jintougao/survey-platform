package org.dromara.survey.survey.support;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.survey.support.utils.JsonSupport;
import org.dromara.survey.survey.domain.Question;
import org.dromara.survey.survey.domain.dto.LogicRuleSaveDto;
import org.dromara.survey.survey.domain.enums.LogicRuleTypeEnum;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 逻辑规则配置态校验公共支撑（问卷版本 / 模板版本共用）
 * <p>跳题 / 选项关联 / 题目关联的冲突校验与归一化统一在此实现，避免两套规则校验漂移。</p>
 */
public final class LogicRuleDefinitionSupport {

    private static final int MAX_RULES_PER_VERSION = 200;

    private LogicRuleDefinitionSupport() {
    }

    /**
     * 规则引用的题目关系行视图（问卷版本题目 / 模板版本题目通用）
     */
    public record RuleRelation(Long id, Long questionId, Integer questionNo) {
    }

    /**
     * 校验并归一化后的规则数据
     */
    public record ValidatedRule(Integer ruleType, String ruleName, Long srcQuestionId, Integer srcQuestionNo,
                                String srcOptionKeys, Long targetQuestionId, Integer targetQuestionNo,
                                Integer jumpEndFlag) {
    }

    public record ValidationResult(List<ValidatedRule> rules, Set<Long> affectedRelationIds) {
    }

    /**
     * 配置态冲突校验并返回归一化规则（保存规则与提交审批共用）
     */
    public static ValidationResult validate(List<RuleRelation> relations, Map<Long, Question> questionMap,
                                            List<LogicRuleSaveDto> ruleList) {
        if (ruleList.size() > MAX_RULES_PER_VERSION) {
            throw new ServiceException("逻辑规则数量超过上限");
        }
        Map<Long, RuleRelation> relationMap = new HashMap<>();
        relations.forEach(r -> relationMap.put(r.id(), r));

        Map<Long, Set<String>> optionKeysCache = new HashMap<>();
        Map<Long, Set<String>> usedJumpOptions = new HashMap<>();
        Set<Long> optionRelationTargets = new HashSet<>();
        Set<String> questionRelationSignatures = new HashSet<>();
        List<ValidatedRule> rules = new ArrayList<>();
        Map<Long, Long> jumpEdges = new HashMap<>();
        Set<Long> affectedRelationIds = new LinkedHashSet<>();

        for (LogicRuleSaveDto rule : ruleList) {
            if (rule == null) {
                throw new ServiceException("逻辑规则不能为空");
            }
            LogicRuleTypeEnum type = LogicRuleTypeEnum.of(rule.getRuleType());
            RuleRelation srcRel = relationMap.get(rule.getSrcQuestionId());
            if (srcRel == null) {
                throw new ServiceException("逻辑规则引用的题目不存在");
            }
            Question srcQuestion = questionMap.get(srcRel.questionId());
            if (srcQuestion == null) {
                throw new ServiceException("逻辑规则引用的题目不存在");
            }
            requireChoiceQuestion(srcQuestion, "逻辑规则的源题必须为选择题");
            Set<String> srcKeys = optionKeysCache.computeIfAbsent(srcQuestion.getId(),
                id -> QuestionDefinitionValidator.optionKeys(JsonSupport.parse(srcQuestion.getOptions())));
            List<String> srcOptionKeys = normalizeOptionKeys(rule.getSrcOptionKeys());
            for (String key : srcOptionKeys) {
                if (!srcKeys.contains(key)) {
                    throw new ServiceException("跳题选项不存在于源题: " + key);
                }
            }

            RuleRelation targetRel = null;
            Integer jumpEndFlag = rule.getJumpEndFlag() == null ? 0 : rule.getJumpEndFlag();

            if (type == LogicRuleTypeEnum.JUMP) {
                if (jumpEndFlag != 0 && jumpEndFlag != 1) {
                    throw new ServiceException("跳题结束标记非法");
                }
                if (srcOptionKeys.isEmpty()) {
                    throw new ServiceException("跳题触发选项不能为空");
                }
                Set<String> used = usedJumpOptions.computeIfAbsent(srcRel.id(), id -> new HashSet<>());
                for (String key : srcOptionKeys) {
                    if (!used.add(key)) {
                        throw new ServiceException("同一选项不能配置多条跳题");
                    }
                }
                if (jumpEndFlag == 0) {
                    if (rule.getTargetQuestionId() == null) {
                        throw new ServiceException("跳题目标题目不能为空");
                    }
                    targetRel = relationMap.get(rule.getTargetQuestionId());
                    if (targetRel == null) {
                        throw new ServiceException("逻辑规则引用的题目不存在");
                    }
                    if (targetRel.questionNo() <= srcRel.questionNo()) {
                        throw new ServiceException("跳题目标题目必须在源题之后");
                    }
                    jumpEdges.put(srcRel.id(), targetRel.id());
                }
                affectedRelationIds.add(srcRel.id());
                if (targetRel != null) {
                    affectedRelationIds.add(targetRel.id());
                }
            } else if (type == LogicRuleTypeEnum.OPTION_RELATION) {
                if (rule.getTargetQuestionId() == null) {
                    throw new ServiceException("选项关联的目标题不能为空");
                }
                targetRel = relationMap.get(rule.getTargetQuestionId());
                if (targetRel == null) {
                    throw new ServiceException("逻辑规则引用的题目不存在");
                }
                Question targetQuestion = questionMap.get(targetRel.questionId());
                if (targetQuestion == null) {
                    throw new ServiceException("逻辑规则引用的题目不存在");
                }
                requireChoiceQuestion(targetQuestion, "选项关联的目标题必须为选择题");
                if (targetRel.questionNo() <= srcRel.questionNo()) {
                    throw new ServiceException("逻辑规则目标题目必须在源题之后");
                }
                if (!optionRelationTargets.add(targetRel.id())) {
                    throw new ServiceException("同一目标题只能配置一条选项关联");
                }
                affectedRelationIds.add(srcRel.id());
                affectedRelationIds.add(targetRel.id());
            } else {
                if (srcOptionKeys.isEmpty()) {
                    throw new ServiceException("题目关联显示条件选项不能为空");
                }
                if (rule.getTargetQuestionId() == null) {
                    throw new ServiceException("题目关联的目标题不能为空");
                }
                targetRel = relationMap.get(rule.getTargetQuestionId());
                if (targetRel == null) {
                    throw new ServiceException("逻辑规则引用的题目不存在");
                }
                if (targetRel.questionNo() <= srcRel.questionNo()) {
                    throw new ServiceException("逻辑规则目标题目必须在源题之后");
                }
                String signature = srcRel.id() + "|" + String.join(",", sortedKeys(srcOptionKeys)) + "|" + targetRel.id();
                if (!questionRelationSignatures.add(signature)) {
                    throw new ServiceException("逻辑规则重复配置");
                }
                affectedRelationIds.add(srcRel.id());
                affectedRelationIds.add(targetRel.id());
            }

            rules.add(new ValidatedRule(
                type.getCode(),
                rule.getRuleName(),
                srcRel.id(),
                srcRel.questionNo(),
                srcOptionKeys.isEmpty() ? null : JsonUtils.toJsonString(srcOptionKeys),
                targetRel == null ? null : targetRel.id(),
                targetRel == null ? null : targetRel.questionNo(),
                type == LogicRuleTypeEnum.JUMP ? jumpEndFlag : 0));
        }
        checkJumpCycle(jumpEdges);
        return new ValidationResult(rules, affectedRelationIds);
    }

    private static void requireChoiceQuestion(Question question, String message) {
        int type = question.getQuestionType() == null ? -1 : question.getQuestionType();
        if (type != 0 && type != 1 && type != 4) {
            throw new ServiceException(message);
        }
    }

    private static List<String> normalizeOptionKeys(List<String> keys) {
        if (keys == null) {
            return List.of();
        }
        return keys.stream().filter(StringUtils::isNotBlank).distinct().collect(Collectors.toList());
    }

    private static List<String> sortedKeys(List<String> keys) {
        return keys.stream().sorted(Comparator.naturalOrder()).collect(Collectors.toList());
    }

    private static void checkJumpCycle(Map<Long, Long> edges) {
        Map<Long, Integer> state = new HashMap<>();
        for (Long start : edges.keySet()) {
            if (state.getOrDefault(start, 0) != 0) {
                continue;
            }
            Map<Long, Integer> path = new LinkedHashMap<>();
            Long current = start;
            while (current != null) {
                int st = state.getOrDefault(current, 0);
                if (st == 1) {
                    throw new ServiceException("逻辑规则不能成环");
                }
                if (st == 2) {
                    break;
                }
                state.put(current, 1);
                path.put(current, 1);
                current = edges.get(current);
            }
            path.keySet().forEach(id -> state.put(id, 2));
        }
    }
}
