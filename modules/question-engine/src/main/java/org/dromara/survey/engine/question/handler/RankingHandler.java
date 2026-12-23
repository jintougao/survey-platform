package org.dromara.survey.engine.question.handler;

import com.fasterxml.jackson.databind.JsonNode;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.survey.engine.question.AnswerKind;
import org.dromara.survey.engine.question.AnswerRenderVo;
import org.dromara.survey.engine.question.AnswerValue;
import org.dromara.survey.engine.question.EngineJson;
import org.dromara.survey.engine.question.OptionItem;
import org.dromara.survey.engine.question.QuestionHandler;
import org.dromara.survey.engine.question.QuestionMeta;
import org.dromara.survey.engine.question.QuestionPayload;
import org.dromara.survey.engine.question.QuestionSchemaParser;
import org.dromara.survey.engine.question.QuestionStatVo;
import org.dromara.survey.engine.question.QuestionSupport;
import org.dromara.survey.engine.question.RenderContext;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 题型 9：排序（对候选项排序）
 * <p>答案 JSON：{"order":["C","A","B"]}；见 §5.1.3。</p>
 */
@Component
public class RankingHandler implements QuestionHandler {

    private final QuestionSchemaParser parser;

    private record RankingSchema(boolean allowPartial, int minRanked) {
    }

    /**
     * 构造排序题处理器
     */
    public RankingHandler(QuestionSchemaParser parser) {
        this.parser = parser;
    }

    /**
     * 题型枚举值
     */
    @Override
    public int type() {
        return 9;
    }

    /**
     * 题型元信息
     */
    @Override
    public QuestionMeta meta() {
        return new QuestionMeta(9, "RANKING", "排序", AnswerKind.JSON, true);
    }

    /**
     * 保存题目时的定义校验
     */
    @Override
    public void validateDefinition(QuestionPayload payload) {
        if (payload.textMaxLength() != null) {
            throw new ServiceException("排序题不支持 textMaxLength");
        }
        List<OptionItem> options = QuestionSupport.parseOptions(payload.options(), false, false);
        if (options.size() < 2) {
            throw new ServiceException("排序题至少需要2个候选项");
        }
        schema(payload, options.size());
    }

    /**
     * 提交答卷时的答案校验
     */
    @Override
    public void validateAnswer(QuestionPayload payload, AnswerValue answer) {
        List<OptionItem> options = QuestionSupport.parseOptions(payload.options(), false, false);
        RankingSchema schema = schema(payload, options.size());
        Set<String> validKeys = new LinkedHashSet<>();
        for (OptionItem option : options) {
            validKeys.add(option.key());
        }
        List<String> order = orderOf(answer);
        if (order.isEmpty()) {
            QuestionSupport.requireAnswered(payload, false, "请完成排序");
            return;
        }
        if (!schema.allowPartial() && order.size() != validKeys.size()) {
            throw new ServiceException("请完成全部候选项排序");
        }
        if (schema.allowPartial() && order.size() < schema.minRanked()) {
            throw new ServiceException("至少需要对" + schema.minRanked() + "项进行排序");
        }
        Set<String> seen = new LinkedHashSet<>();
        for (String key : order) {
            if (!validKeys.contains(key)) {
                throw new ServiceException("候选项不存在: " + key);
            }
            if (!seen.add(key)) {
                throw new ServiceException("排序项重复: " + key);
            }
        }
    }

    /**
     * 统计
     */
    @Override
    public QuestionStatVo stat(QuestionPayload payload, List<AnswerValue> answers) {
        List<OptionItem> options = QuestionSupport.parseOptions(payload.options(), false, false);
        Map<String, Long> rankedCount = new LinkedHashMap<>();
        Map<String, Long> rankSum = new LinkedHashMap<>();
        Map<String, Long> firstCount = new LinkedHashMap<>();
        for (OptionItem option : options) {
            rankedCount.put(option.key(), 0L);
            rankSum.put(option.key(), 0L);
            firstCount.put(option.key(), 0L);
        }
        long answered = 0;
        if (answers != null) {
            for (AnswerValue answer : answers) {
                List<String> order = orderOf(answer);
                if (order.isEmpty()) {
                    continue;
                }
                answered++;
                for (int i = 0; i < order.size(); i++) {
                    String key = order.get(i);
                    if (rankedCount.containsKey(key)) {
                        rankedCount.merge(key, 1L, Long::sum);
                        rankSum.merge(key, (long) (i + 1), Long::sum);
                        if (i == 0) {
                            firstCount.merge(key, 1L, Long::sum);
                        }
                    }
                }
            }
        }
        QuestionStatVo vo = new QuestionStatVo();
        vo.setQuestionType(9);
        vo.setAnsweredCount(answered);
        List<QuestionStatVo.RankingStat> stats = new ArrayList<>();
        for (OptionItem option : options) {
            QuestionStatVo.RankingStat stat = new QuestionStatVo.RankingStat();
            stat.setKey(option.key());
            stat.setLabel(option.label());
            stat.setRankedCount(rankedCount.get(option.key()));
            stat.setFirstPlaceCount(firstCount.get(option.key()));
            long count = rankedCount.get(option.key());
            stat.setAvgRank(count == 0 ? null : BigDecimal.valueOf(rankSum.get(option.key()))
                .divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP));
            stats.add(stat);
        }
        vo.setRankingStats(stats);
        return vo;
    }

    /**
     * 回显
     */
    @Override
    public AnswerRenderVo render(QuestionPayload payload, AnswerValue answer, RenderContext ctx) {
        Map<String, OptionItem> optionMap = QuestionSupport.indexByKey(QuestionSupport.parseOptions(payload.options(), false, false));
        List<String> parts = new ArrayList<>();
        int idx = 1;
        for (String key : orderOf(answer)) {
            OptionItem option = optionMap.get(key);
            String label = option == null ? key : option.label();
            if (ctx != null && ctx.localizer() != null) {
                label = ctx.localizer().localize(ctx.lang(), label);
            }
            parts.add(idx++ + ". " + label);
        }
        AnswerRenderVo vo = new AnswerRenderVo();
        vo.setDisplayText(String.join(" ", parts));
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("order", orderOf(answer));
        vo.setData(data);
        return vo;
    }

    /**
     * 提取排序作答的顺序列表
     */
    private List<String> orderOf(AnswerValue answer) {
        List<String> order = new ArrayList<>();
        if (answer == null) {
            return order;
        }
        JsonNode node = EngineJson.parse(answer.json());
        if (!node.isObject()) {
            return order;
        }
        JsonNode orderNode = node.get("order");
        if (orderNode == null || !orderNode.isArray()) {
            return order;
        }
        for (JsonNode item : orderNode) {
            if (item.isTextual() || item.isNumber()) {
                order.add(item.asText());
            }
        }
        return order;
    }

    /**
     * 解析并校验排序题 schema
     */
    private RankingSchema schema(QuestionPayload payload, int optionCount) {
        JsonNode schema = parser.parse(payload.optionsSchema());
        boolean allowPartial = false;
        int minRanked = 1;
        if (!schema.isMissingNode() && !schema.isNull()) {
            if (!schema.isObject()) {
                throw new ServiceException("排序题 optionsSchema 格式非法");
            }
            allowPartial = schema.has("allowPartial") && schema.get("allowPartial").asBoolean(false);
            if (allowPartial && schema.has("minRanked") && !schema.get("minRanked").isNull()) {
                if (!schema.get("minRanked").isNumber()) {
                    throw new ServiceException("排序题 minRanked 非法");
                }
                minRanked = schema.get("minRanked").asInt();
            }
            if (allowPartial && (minRanked < 1 || minRanked > optionCount)) {
                throw new ServiceException("排序题 minRanked 非法");
            }
        }
        return new RankingSchema(allowPartial, minRanked);
    }
}
