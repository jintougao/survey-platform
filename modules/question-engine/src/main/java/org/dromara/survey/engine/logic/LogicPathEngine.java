package org.dromara.survey.engine.logic;

import org.dromara.survey.engine.param.ParamContext;
import org.dromara.survey.engine.question.AnswerValue;
import org.dromara.survey.engine.question.EngineJson;
import org.dromara.survey.engine.rule.RuleEngine;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 逻辑路径重算组件（纯计算、无 DB 依赖；提交裁决与回显共用）
 * <p>
 * 见《问卷题目架构设计》§5.16：跳题 &gt; 选项关联 &gt; 题目关联；按 question_no 升序单次遍历；
 * 被跳过 / 隐藏 / 终态之后的答案不参与 rule_json.required 求值。
 * </p>
 */
public final class LogicPathEngine {

    /**
     * 私有构造，工具类禁止实例化
     */
    private LogicPathEngine() {
    }

    /**
     * 重算作答路径与有效状态
     *
     * @param questions   题目（任意顺序，内部按 questionNo 升序）
     * @param logicRules  同版本逻辑规则
     * @param answersByNo 当前答案（按题号索引；不会修改入参）
     * @param paramCtx    外部参数上下文
     */
    public static LogicPathResult recalculate(List<LogicQuestion> questions, List<LogicRule> logicRules,
                                              Map<Integer, AnswerValue> answersByNo, ParamContext paramCtx) {
        List<LogicQuestion> sorted = new ArrayList<>(questions == null ? List.of() : questions);
        sorted.sort(Comparator.comparingInt(LogicQuestion::questionNo));
        Map<Long, Integer> idToNo = new HashMap<>();
        Map<Integer, LogicQuestion> byNo = new HashMap<>();
        for (LogicQuestion question : sorted) {
            if (question.id() != null) {
                idToNo.put(question.id(), question.questionNo());
            }
            byNo.put(question.questionNo(), question);
        }
        Map<Integer, List<LogicRule>> jumpRules = new HashMap<>();
        Map<Integer, List<LogicRule>> optionLinkRules = new HashMap<>();
        Map<Integer, List<LogicRule>> questionLinkRules = new HashMap<>();
        if (logicRules != null) {
            for (LogicRule rule : logicRules) {
                // 优先按题目ID解析当前题号（题目重排后规则快照题号可能滞后，ID 是稳定标识）
                Integer srcNo = rule.srcQuestionId() != null ? idToNo.get(rule.srcQuestionId()) : null;
                if (srcNo == null) {
                    srcNo = rule.srcQuestionNo();
                }
                Integer targetNo = rule.targetQuestionId() != null ? idToNo.get(rule.targetQuestionId()) : null;
                if (targetNo == null) {
                    targetNo = rule.targetQuestionNo();
                }
                LogicRule normalized = new LogicRule(rule.ruleType(), rule.srcQuestionId(), srcNo, rule.srcOptionKeys(),
                    rule.targetQuestionId(), targetNo, rule.jumpEndFlag());
                switch (rule.ruleType()) {
                    case LogicRule.JUMP -> {
                        if (srcNo != null) {
                            jumpRules.computeIfAbsent(srcNo, k -> new ArrayList<>()).add(normalized);
                        }
                    }
                    case LogicRule.OPTION_LINK -> {
                        if (targetNo != null) {
                            optionLinkRules.computeIfAbsent(targetNo, k -> new ArrayList<>()).add(normalized);
                        }
                    }
                    case LogicRule.QUESTION_LINK -> {
                        if (targetNo != null) {
                            questionLinkRules.computeIfAbsent(targetNo, k -> new ArrayList<>()).add(normalized);
                        }
                    }
                    default -> {
                        // 未知规则类型忽略
                    }
                }
            }
        }
        Map<Integer, AnswerValue> answers = answersByNo == null ? new HashMap<>() : new HashMap<>(answersByNo);
        List<Integer> reached = new ArrayList<>();
        List<Integer> skipped = new ArrayList<>();
        List<Integer> hidden = new ArrayList<>();
        Set<Integer> reachedSet = new HashSet<>();
        Map<Integer, List<String>> optionPool = new LinkedHashMap<>();
        boolean jumpEnded = false;

        int i = 0;
        while (i < sorted.size()) {
            LogicQuestion question = sorted.get(i);
            List<LogicRule> linkage = questionLinkRules.get(question.questionNo());
            if (linkage != null && !linkage.isEmpty() && !linkageHit(linkage, reachedSet, answers)) {
                hidden.add(question.questionNo());
                i++;
                continue;
            }
            reached.add(question.questionNo());
            reachedSet.add(question.questionNo());
            if (isChoice(question.questionType())) {
                optionPool.put(question.questionNo(),
                    runtimePool(question, optionLinkRules.get(question.questionNo()), reachedSet, answers));
            }
            LogicRule jump = jumpHit(jumpRules.get(question.questionNo()), answers.get(question.questionNo()));
            if (jump != null) {
                if (jump.jumpEndFlag() || jump.targetQuestionNo() == null) {
                    jumpEnded = true;
                    break;
                }
                int targetIndex = indexOf(sorted, jump.targetQuestionNo());
                if (targetIndex <= i) {
                    // 非法回跳保护：终止路径，避免死循环
                    break;
                }
                for (int k = i + 1; k < targetIndex; k++) {
                    skipped.add(sorted.get(k).questionNo());
                }
                i = targetIndex;
                continue;
            }
            i++;
        }

        Map<Integer, AnswerValue> pathAnswers = new HashMap<>();
        for (Integer no : reached) {
            if (answers.containsKey(no)) {
                pathAnswers.put(no, answers.get(no));
            }
        }
        List<LogicQuestion> reachedQuestions = new ArrayList<>();
        for (LogicQuestion question : sorted) {
            if (reachedSet.contains(question.questionNo())) {
                reachedQuestions.add(question);
            }
        }
        Map<Long, EffectiveFlags> flags = RuleEngine.evaluate(reachedQuestions, pathAnswers, paramCtx, optionPool);
        List<Integer> effectiveVisibleNos = new ArrayList<>();
        List<Integer> effectiveRequiredNos = new ArrayList<>();
        for (LogicQuestion question : sorted) {
            EffectiveFlags flag = flags.get(question.id());
            if (flag == null) {
                continue;
            }
            if (flag.visible()) {
                effectiveVisibleNos.add(question.questionNo());
            }
            if (flag.required()) {
                effectiveRequiredNos.add(question.questionNo());
            }
        }
        return new LogicPathResult(reached, skipped, hidden, optionPool, flags, jumpEnded,
            effectiveVisibleNos, effectiveRequiredNos);
    }

    /**
     * 判断题型是否为选择题（单选/多选/下拉）
     */
    private static boolean isChoice(int type) {
        return type == 0 || type == 1 || type == 4;
    }

    /**
     * 在升序题目列表中查找指定题号的索引，未找到返回 -1
     */
    private static int indexOf(List<LogicQuestion> sorted, int questionNo) {
        for (int i = 0; i < sorted.size(); i++) {
            if (sorted.get(i).questionNo() == questionNo) {
                return i;
            }
        }
        return -1;
    }

    /**
     * 判断选项关联规则是否命中（源题目已到达且所选选项与规则源选项有交集）
     */
    private static boolean linkageHit(List<LogicRule> rules, Set<Integer> reachedSet, Map<Integer, AnswerValue> answers) {
        for (LogicRule rule : rules) {
            if (rule.srcQuestionNo() == null || !reachedSet.contains(rule.srcQuestionNo())) {
                continue;
            }
            if (optionIntersect(answers.get(rule.srcQuestionNo()), rule.srcOptionKeys())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 查找命中的跳题规则（源选项与作答有交集）
     */
    private static LogicRule jumpHit(List<LogicRule> rules, AnswerValue sourceAnswer) {
        if (rules == null || rules.isEmpty()) {
            return null;
        }
        for (LogicRule rule : rules) {
            if (optionIntersect(sourceAnswer, rule.srcOptionKeys())) {
                return rule;
            }
        }
        return null;
    }

    /**
     * 计算题目的运行时选项池（按关联规则过滤可用选项）
     */
    private static List<String> runtimePool(LogicQuestion question, List<LogicRule> rules,
                                            Set<Integer> reachedSet, Map<Integer, AnswerValue> answers) {
        List<String> base = question.optionKeys() == null ? List.of() : question.optionKeys();
        if (rules == null || rules.isEmpty()) {
            return new ArrayList<>(base);
        }
        LogicRule rule = rules.get(0);
        if (rule.srcQuestionNo() == null || !reachedSet.contains(rule.srcQuestionNo())) {
            return new ArrayList<>();
        }
        List<String> selected = answerKeys(answers.get(rule.srcQuestionNo()));
        if (rule.srcOptionKeys() != null && !rule.srcOptionKeys().isEmpty()) {
            selected.retainAll(rule.srcOptionKeys());
        }
        List<String> pool = new ArrayList<>();
        for (String key : base) {
            if (selected.contains(key)) {
                pool.add(key);
            }
        }
        return pool;
    }

    /**
     * 判断作答选项与规则选项集合是否有交集
     */
    private static boolean optionIntersect(AnswerValue answer, List<String> keys) {
        if (keys == null || keys.isEmpty()) {
            return false;
        }
        List<String> selected = answerKeys(answer);
        for (String key : keys) {
            if (selected.contains(key)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 提取作答的选项键列表
     */
    private static List<String> answerKeys(AnswerValue answer) {
        if (answer == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(EngineJson.optionKeys(answer.options()));
    }
}
