package org.dromara.survey.engine.question.handler;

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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 选择题型基类（单选 0 / 多选 1 / 下拉 4）：定义校验、答案校验、统计与回显
 */
public abstract class AbstractChoiceHandler implements QuestionHandler {

    private final int type;
    private final String code;
    private final String label;
    private final boolean multi;
    protected final QuestionSchemaParser parser;

    /**
     * 构造选择题处理器
     */
    protected AbstractChoiceHandler(int type, String code, String label, boolean multi, QuestionSchemaParser parser) {
        this.type = type;
        this.code = code;
        this.label = label;
        this.multi = multi;
        this.parser = parser;
    }

    /**
     * 题型枚举值
     */
    @Override
    public int type() {
        return type;
    }

    /**
     * 题型元信息
     */
    @Override
    public QuestionMeta meta() {
        return new QuestionMeta(type, code, label, AnswerKind.OPTIONS, true);
    }

    /**
     * 解析题目选项列表
     */
    protected List<OptionItem> options(QuestionPayload payload) {
        return QuestionSupport.parseOptions(payload.options(), false, false);
    }

    /**
     * 保存题目时的定义校验
     */
    @Override
    public void validateDefinition(QuestionPayload payload) {
        if (!QuestionSupport.isBlank(payload.optionsSchema())) {
            throw new ServiceException("选择题不支持 optionsSchema");
        }
        if (payload.textMaxLength() != null) {
            throw new ServiceException("选择题不支持 textMaxLength");
        }
        List<OptionItem> options = options(payload);
        if (options.size() < 2) {
            throw new ServiceException("选择题至少需要2个选项");
        }
        if (options.size() > 50) {
            throw new ServiceException("选项数量不能超过50项");
        }
    }

    /**
     * 提交答卷时的答案校验
     */
    @Override
    public void validateAnswer(QuestionPayload payload, AnswerValue answer) {
        List<OptionItem> options = options(payload);
        Set<String> validKeys = options.stream().map(OptionItem::key).collect(Collectors.toSet());
        List<String> keys = AnswerValueSupport.distinctKeys(answer);
        if (keys.isEmpty()) {
            QuestionSupport.requireAnswered(payload, false, "请选择答案");
            return;
        }
        if (!multi && keys.size() != 1) {
            throw new ServiceException("该题仅允许选择一个选项");
        }
        for (String key : keys) {
            if (!validKeys.contains(key)) {
                throw new ServiceException("选项不存在: " + key);
            }
        }
    }

    /**
     * 统计
     */
    @Override
    public QuestionStatVo stat(QuestionPayload payload, List<AnswerValue> answers) {
        List<OptionItem> options = options(payload);
        Map<String, Long> counts = new LinkedHashMap<>();
        for (OptionItem item : options) {
            counts.put(item.key(), 0L);
        }
        long answered = 0;
        if (answers != null) {
            for (AnswerValue answer : answers) {
                List<String> keys = AnswerValueSupport.distinctKeys(answer);
                if (keys.isEmpty()) {
                    continue;
                }
                answered++;
                for (String key : keys) {
                    if (counts.containsKey(key)) {
                        counts.merge(key, 1L, Long::sum);
                    }
                }
            }
        }
        QuestionStatVo vo = new QuestionStatVo();
        vo.setQuestionType(type);
        vo.setAnsweredCount(answered);
        List<QuestionStatVo.OptionStat> stats = new ArrayList<>();
        for (OptionItem item : options) {
            QuestionStatVo.OptionStat stat = new QuestionStatVo.OptionStat();
            stat.setKey(item.key());
            stat.setLabel(item.label());
            stat.setCount(counts.get(item.key()));
            stats.add(stat);
        }
        vo.setOptionStats(stats);
        return vo;
    }

    /**
     * 回显
     */
    @Override
    public AnswerRenderVo render(QuestionPayload payload, AnswerValue answer, RenderContext ctx) {
        Map<String, OptionItem> optionMap = QuestionSupport.indexByKey(options(payload));
        List<String> labels = new ArrayList<>();
        for (String key : AnswerValueSupport.distinctKeys(answer)) {
            OptionItem item = optionMap.get(key);
            String text = item == null ? key : item.label();
            if (ctx != null && ctx.localizer() != null) {
                text = ctx.localizer().localize(ctx.lang(), text);
            }
            labels.add(text);
        }
        AnswerRenderVo vo = new AnswerRenderVo();
        vo.setDisplayText(String.join("、", labels));
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("options", AnswerValueSupport.distinctKeys(answer));
        vo.setData(data);
        return vo;
    }

    /**
     * 答案选项键解析（去重、保序）
     */
    static final class AnswerValueSupport {

        private AnswerValueSupport() {
        }

        static List<String> distinctKeys(AnswerValue answer) {
            if (answer == null) {
                return new ArrayList<>();
            }
            List<String> keys = EngineJson.optionKeys(answer.options());
            return new ArrayList<>(new LinkedHashSet<>(keys));
        }
    }
}
