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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 题型 2：评分（rating_mode=0 数值量表 / rating_mode=1 选项量表）
 * <p>见《问卷题目架构设计》§5.1.2 / §5.7。</p>
 */
@Component
public class RatingHandler implements QuestionHandler {

    private static final BigDecimal DEFAULT_STEP = BigDecimal.ONE;
    private final QuestionSchemaParser parser;

    /**
     * 构造评分题处理器
     */
    public RatingHandler(QuestionSchemaParser parser) {
        this.parser = parser;
    }

    /**
     * 题型枚举值
     */
    @Override
    public int type() {
        return 2;
    }

    /**
     * 题型元信息
     */
    @Override
    public QuestionMeta meta() {
        return new QuestionMeta(2, "RATING", "评分", AnswerKind.RATING, true);
    }

    /**
     * 保存题目时的定义校验
     */
    @Override
    public void validateDefinition(QuestionPayload payload) {
        int mode = payload.ratingModeOrDefault();
        if (mode != 0 && mode != 1) {
            throw new ServiceException("评分量表模式非法");
        }
        if (payload.textMaxLength() != null) {
            throw new ServiceException("评分题不支持 textMaxLength");
        }
        if (mode == 0) {
            JsonNode options = EngineJson.parse(payload.options());
            if (!options.isMissingNode() && !options.isNull() && !(options.isArray() && options.isEmpty())) {
                throw new ServiceException("评分题数值量表不使用选项");
            }
            JsonNode schema = EngineJson.parse(payload.optionsSchema());
            if (!schema.isObject()) {
                throw new ServiceException("评分题数值量表必须配置 optionsSchema");
            }
            BigDecimal min = payload.minValue() != null ? payload.minValue() : EngineJson.decimal(schema, "min");
            BigDecimal max = payload.maxValue() != null ? payload.maxValue() : EngineJson.decimal(schema, "max");
            if (min == null || max == null) {
                throw new ServiceException("评分题数值量表必须配置最小值与最大值");
            }
            if (min.compareTo(max) >= 0) {
                throw new ServiceException("评分题最小值必须小于最大值");
            }
            if (schema.has("step") && !schema.get("step").isNull()) {
                if (!schema.get("step").isNumber()) {
                    throw new ServiceException("评分步长非法");
                }
                BigDecimal step = schema.get("step").decimalValue();
                BigDecimal range = max.subtract(min);
                if (step.compareTo(new BigDecimal("0.01")) < 0 || step.compareTo(range) > 0) {
                    throw new ServiceException("评分步长非法");
                }
            }
        } else {
            if (!QuestionSupport.isBlank(payload.optionsSchema())) {
                throw new ServiceException("评分题选项量表不支持 optionsSchema");
            }
            List<OptionItem> options = QuestionSupport.parseOptions(payload.options(), true, true);
            if (options.size() < 2) {
                throw new ServiceException("评分题选项量表至少需要2个选项");
            }
        }
    }

    /**
     * 提交答卷时的答案校验
     */
    @Override
    public void validateAnswer(QuestionPayload payload, AnswerValue answer) {
        int mode = payload.ratingModeOrDefault();
        if (mode == 1) {
            List<OptionItem> options = QuestionSupport.parseOptions(payload.options(), true, true);
            Map<String, OptionItem> optionMap = QuestionSupport.indexByKey(options);
            List<String> keys = answer == null ? List.of() : EngineJson.optionKeys(answer.options());
            if (keys.isEmpty()) {
                QuestionSupport.requireAnswered(payload, false, "请选择评分选项");
                return;
            }
            if (keys.size() != 1) {
                throw new ServiceException("评分题仅允许选择一个选项");
            }
            OptionItem item = optionMap.get(keys.get(0));
            if (item == null) {
                throw new ServiceException("选项不存在: " + keys.get(0));
            }
            if (answer.rating() != null && item.score() != null && answer.rating().compareTo(item.score()) != 0) {
                throw new ServiceException("评分分值无效");
            }
            return;
        }
        if (answer == null || answer.rating() == null) {
            QuestionSupport.requireAnswered(payload, false, "请填写评分");
            return;
        }
        BigDecimal min = payload.minValue() != null ? payload.minValue() : requiredSchema(payload, "min");
        BigDecimal max = payload.maxValue() != null ? payload.maxValue() : requiredSchema(payload, "max");
        BigDecimal value = answer.rating();
        if (value.compareTo(min) < 0 || value.compareTo(max) > 0) {
            throw new ServiceException("评分超出范围");
        }
        BigDecimal step = stepOf(payload);
        if (value.subtract(min).remainder(step).compareTo(BigDecimal.ZERO) != 0) {
            throw new ServiceException("评分值不符合步长");
        }
    }

    /**
     * 统计
     */
    @Override
    public QuestionStatVo stat(QuestionPayload payload, List<AnswerValue> answers) {
        QuestionStatVo vo = new QuestionStatVo();
        vo.setQuestionType(2);
        if (payload.ratingModeOrDefault() == 1) {
            statOptionScale(payload, answers, vo);
        } else {
            statNumeric(payload, answers, vo);
        }
        return vo;
    }

    /**
     * 统计数值量表评分题的分布与均值
     */
    private void statNumeric(QuestionPayload payload, List<AnswerValue> answers, QuestionStatVo vo) {
        Map<BigDecimal, Long> dist = new LinkedHashMap<>();
        BigDecimal sum = BigDecimal.ZERO;
        BigDecimal min = null;
        BigDecimal max = null;
        long answered = 0;
        if (answers != null) {
            for (AnswerValue answer : answers) {
                if (answer == null || answer.rating() == null) {
                    continue;
                }
                answered++;
                BigDecimal v = answer.rating();
                dist.merge(v, 1L, Long::sum);
                sum = sum.add(v);
                min = min == null || v.compareTo(min) < 0 ? v : min;
                max = max == null || v.compareTo(max) > 0 ? v : max;
            }
        }
        vo.setAnsweredCount(answered);
        if (answered > 0) {
            vo.setAvg(sum.divide(BigDecimal.valueOf(answered), 2, java.math.RoundingMode.HALF_UP));
            vo.setMin(min);
            vo.setMax(max);
        }
        List<QuestionStatVo.DistributionItem> items = new ArrayList<>();
        for (Map.Entry<BigDecimal, Long> e : dist.entrySet()) {
            QuestionStatVo.DistributionItem item = new QuestionStatVo.DistributionItem();
            item.setValue(e.getKey());
            item.setCount(e.getValue());
            items.add(item);
        }
        vo.setDistribution(items);
    }

    /**
     * 统计选项量表评分题的分布与均值
     */
    private void statOptionScale(QuestionPayload payload, List<AnswerValue> answers, QuestionStatVo vo) {
        List<OptionItem> options = QuestionSupport.parseOptions(payload.options(), true, true);
        Map<String, Long> counts = new LinkedHashMap<>();
        for (OptionItem item : options) {
            counts.put(item.key(), 0L);
        }
        Map<BigDecimal, Long> dist = new LinkedHashMap<>();
        BigDecimal sum = BigDecimal.ZERO;
        BigDecimal min = null;
        BigDecimal max = null;
        long answered = 0;
        if (answers != null) {
            for (AnswerValue answer : answers) {
                List<String> keys = answer == null ? List.of() : EngineJson.optionKeys(answer.options());
                if (keys.size() != 1 || !counts.containsKey(keys.get(0))) {
                    continue;
                }
                answered++;
                counts.merge(keys.get(0), 1L, Long::sum);
                OptionItem item = options.stream().filter(o -> o.key().equals(keys.get(0))).findFirst().orElse(null);
                if (item != null && item.score() != null) {
                    BigDecimal score = item.score();
                    dist.merge(score, 1L, Long::sum);
                    sum = sum.add(score);
                    min = min == null || score.compareTo(min) < 0 ? score : min;
                    max = max == null || score.compareTo(max) > 0 ? score : max;
                }
            }
        }
        vo.setAnsweredCount(answered);
        if (answered > 0) {
            vo.setAvg(sum.divide(BigDecimal.valueOf(answered), 2, java.math.RoundingMode.HALF_UP));
            vo.setMin(min);
            vo.setMax(max);
        }
        List<QuestionStatVo.OptionStat> optionStats = new ArrayList<>();
        for (OptionItem item : options) {
            QuestionStatVo.OptionStat stat = new QuestionStatVo.OptionStat();
            stat.setKey(item.key());
            stat.setLabel(item.label());
            stat.setScore(item.score());
            stat.setCount(counts.get(item.key()));
            optionStats.add(stat);
        }
        vo.setOptionStats(optionStats);
        List<QuestionStatVo.DistributionItem> items = new ArrayList<>();
        for (Map.Entry<BigDecimal, Long> e : dist.entrySet()) {
            QuestionStatVo.DistributionItem item = new QuestionStatVo.DistributionItem();
            item.setValue(e.getKey());
            item.setCount(e.getValue());
            items.add(item);
        }
        vo.setDistribution(items);
    }

    /**
     * 回显
     */
    @Override
    public AnswerRenderVo render(QuestionPayload payload, AnswerValue answer, RenderContext ctx) {
        AnswerRenderVo vo = new AnswerRenderVo();
        if (payload.ratingModeOrDefault() == 1) {
            Map<String, OptionItem> optionMap = QuestionSupport.indexByKey(QuestionSupport.parseOptions(payload.options(), true, true));
            List<String> keys = answer == null ? List.of() : EngineJson.optionKeys(answer.options());
            String key = keys.isEmpty() ? null : keys.get(0);
            OptionItem item = key == null ? null : optionMap.get(key);
            String label = item == null ? (key == null ? "" : key) : item.label();
            if (ctx != null && ctx.localizer() != null) {
                label = ctx.localizer().localize(ctx.lang(), label);
            }
            vo.setDisplayText(label);
        } else {
            vo.setDisplayText(answer == null || answer.rating() == null ? "" : QuestionSupport.plain(answer.rating()));
        }
        return vo;
    }

    /**
     * 读取评分题 schema 的必填数值字段
     */
    private BigDecimal requiredSchema(QuestionPayload payload, String field) {
        JsonNode schema = EngineJson.parse(payload.optionsSchema());
        BigDecimal value = schema.isObject() ? EngineJson.decimal(schema, field) : null;
        if (value == null) {
            throw new ServiceException("评分题未配置最小值/最大值");
        }
        return value;
    }

    /**
     * 读取评分步长，未配置时返回默认步长
     */
    private BigDecimal stepOf(QuestionPayload payload) {
        JsonNode schema = EngineJson.parse(payload.optionsSchema());
        if (schema.isObject() && schema.has("step") && schema.get("step").isNumber()) {
            return schema.get("step").decimalValue();
        }
        return DEFAULT_STEP;
    }
}
