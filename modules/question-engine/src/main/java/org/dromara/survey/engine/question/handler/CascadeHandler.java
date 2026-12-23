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
import org.dromara.survey.engine.question.QuestionSchemaParser;
import org.dromara.survey.engine.question.QuestionStatVo;
import org.dromara.survey.engine.question.QuestionSupport;
import org.dromara.survey.engine.question.RenderContext;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 题型 8：级联（逐级下拉）
 * <p>答案 JSON：{"path":["440000","440300"]}；见 §5.1.3。</p>
 */
@Component
public class CascadeHandler implements QuestionHandler {

    private static final int MAX_OPTIONS = 2000;
    private final QuestionSchemaParser parser;

    private record Level(String key, String label) {
    }

    private record CascadeOption(String key, String label, String level, String parent) {
    }

    private record CascadeSchema(List<Level> levels, List<CascadeOption> options, int minDepth, boolean requireFullPath) {
    }

    /**
     * 构造级联题处理器
     */
    public CascadeHandler(QuestionSchemaParser parser) {
        this.parser = parser;
    }

    /**
     * 题型枚举值
     */
    @Override
    public int type() {
        return 8;
    }

    /**
     * 题型元信息
     */
    @Override
    public QuestionMeta meta() {
        return new QuestionMeta(8, "CASCADE", "级联", AnswerKind.JSON, true);
    }

    /**
     * 保存题目时的定义校验
     */
    @Override
    public void validateDefinition(QuestionPayload payload) {
        if (!QuestionSupport.isBlank(payload.options())) {
            throw new ServiceException("级联题不支持 options");
        }
        schema(payload);
    }

    /**
     * 提交答卷时的答案校验
     */
    @Override
    public void validateAnswer(QuestionPayload payload, AnswerValue answer) {
        CascadeSchema schema = schema(payload);
        List<String> path = pathOf(answer);
        if (path.isEmpty()) {
            QuestionSupport.requireAnswered(payload, false, "请选择答案");
            return;
        }
        if (path.size() < schema.minDepth() || path.size() > schema.levels().size()) {
            throw new ServiceException("级联题选择深度不合法");
        }
        if (schema.requireFullPath() && path.size() != schema.levels().size()) {
            throw new ServiceException("级联题必须选择到末级");
        }
        Map<String, CascadeOption> optionMap = new LinkedHashMap<>();
        for (CascadeOption option : schema.options()) {
            optionMap.put(option.key(), option);
        }
        for (int i = 0; i < path.size(); i++) {
            CascadeOption option = optionMap.get(path.get(i));
            if (option == null) {
                throw new ServiceException("级联选项不存在: " + path.get(i));
            }
            if (!option.level().equals(schema.levels().get(i).key())) {
                throw new ServiceException("级联选项层级不匹配: " + path.get(i));
            }
            if (i > 0) {
                CascadeOption parent = optionMap.get(path.get(i - 1));
                if (parent == null || !path.get(i - 1).equals(option.parent())) {
                    throw new ServiceException("级联选项父子关系不连续");
                }
            }
        }
    }

    /**
     * 统计
     */
    @Override
    public QuestionStatVo stat(QuestionPayload payload, List<AnswerValue> answers) {
        CascadeSchema schema = schema(payload);
        Map<String, Map<String, Long>> levelCounts = new LinkedHashMap<>();
        for (Level level : schema.levels()) {
            Map<String, Long> counts = new LinkedHashMap<>();
            for (CascadeOption option : schema.options()) {
                if (option.level().equals(level.key())) {
                    counts.put(option.key(), 0L);
                }
            }
            levelCounts.put(level.key(), counts);
        }
        long answered = 0;
        if (answers != null) {
            for (AnswerValue answer : answers) {
                List<String> path = pathOf(answer);
                if (path.isEmpty()) {
                    continue;
                }
                answered++;
                for (int i = 0; i < Math.min(path.size(), schema.levels().size()); i++) {
                    Map<String, Long> counts = levelCounts.get(schema.levels().get(i).key());
                    if (counts.containsKey(path.get(i))) {
                        counts.merge(path.get(i), 1L, Long::sum);
                    }
                }
            }
        }
        QuestionStatVo vo = new QuestionStatVo();
        vo.setQuestionType(8);
        vo.setAnsweredCount(answered);
        List<QuestionStatVo.CascadeStat> stats = new ArrayList<>();
        for (Level level : schema.levels()) {
            QuestionStatVo.CascadeStat stat = new QuestionStatVo.CascadeStat();
            stat.setLevelKey(level.key());
            stat.setLevelLabel(level.label());
            List<QuestionStatVo.ValueCount> values = new ArrayList<>();
            for (CascadeOption option : schema.options()) {
                if (!option.level().equals(level.key())) {
                    continue;
                }
                QuestionStatVo.ValueCount vc = new QuestionStatVo.ValueCount();
                vc.setKey(option.key());
                vc.setLabel(option.label());
                vc.setCount(levelCounts.get(level.key()).get(option.key()));
                values.add(vc);
            }
            stat.setValues(values);
            stats.add(stat);
        }
        vo.setCascadeStats(stats);
        return vo;
    }

    /**
     * 回显
     */
    @Override
    public AnswerRenderVo render(QuestionPayload payload, AnswerValue answer, RenderContext ctx) {
        CascadeSchema schema = schema(payload);
        Map<String, CascadeOption> optionMap = new LinkedHashMap<>();
        for (CascadeOption option : schema.options()) {
            optionMap.put(option.key(), option);
        }
        List<String> labels = new ArrayList<>();
        for (String key : pathOf(answer)) {
            CascadeOption option = optionMap.get(key);
            String label = option == null ? key : option.label();
            if (ctx != null && ctx.localizer() != null) {
                label = ctx.localizer().localize(ctx.lang(), label);
            }
            labels.add(label);
        }
        AnswerRenderVo vo = new AnswerRenderVo();
        vo.setDisplayText(String.join(" / ", labels));
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("path", pathOf(answer));
        data.put("labels", labels);
        vo.setData(data);
        return vo;
    }

    /**
     * 提取级联作答的路径列表
     */
    private List<String> pathOf(AnswerValue answer) {
        List<String> path = new ArrayList<>();
        if (answer == null) {
            return path;
        }
        JsonNode node = EngineJson.parse(answer.json());
        if (!node.isObject()) {
            return path;
        }
        JsonNode pathNode = node.get("path");
        if (pathNode == null || !pathNode.isArray()) {
            return path;
        }
        for (JsonNode item : pathNode) {
            if (item.isTextual() || item.isNumber()) {
                path.add(item.asText());
            }
        }
        return path;
    }

    /**
     * 解析并校验级联题 schema
     */
    private CascadeSchema schema(QuestionPayload payload) {
        JsonNode schema = parser.parse(payload.optionsSchema());
        if (!schema.isObject()) {
            throw new ServiceException("级联题必须配置 optionsSchema");
        }
        JsonNode levelsNode = schema.get("levels");
        if (levelsNode == null || !levelsNode.isArray() || levelsNode.isEmpty() || levelsNode.size() > 5) {
            throw new ServiceException("级联题层级数量须在1~5之间");
        }
        List<Level> levels = new ArrayList<>();
        Map<String, Integer> levelIndex = new LinkedHashMap<>();
        for (JsonNode item : levelsNode) {
            String key = EngineJson.text(item, "key");
            String label = EngineJson.text(item, "label");
            if (key == null || key.isBlank() || label == null || label.isBlank()) {
                throw new ServiceException("级联题层级配置非法");
            }
            if (levelIndex.put(key, levels.size()) != null) {
                throw new ServiceException("级联题层级key重复: " + key);
            }
            levels.add(new Level(key, label));
        }
        JsonNode optionsNode = schema.get("options");
        if (optionsNode == null || !optionsNode.isArray() || optionsNode.isEmpty()) {
            throw new ServiceException("级联题必须配置选项");
        }
        if (optionsNode.size() > MAX_OPTIONS) {
            throw new ServiceException("级联题选项数量不能超过" + MAX_OPTIONS);
        }
        List<CascadeOption> options = new ArrayList<>();
        Map<String, CascadeOption> optionMap = new LinkedHashMap<>();
        // 第一遍：只做选项自身字段（key/label/level）校验，全部入表
        for (JsonNode item : optionsNode) {
            String key = EngineJson.text(item, "key");
            String label = EngineJson.text(item, "label");
            String level = EngineJson.text(item, "level");
            String parent = EngineJson.text(item, "parent");
            if (key == null || key.isBlank() || label == null || label.isBlank()) {
                throw new ServiceException("级联题选项配置非法");
            }
            if (optionMap.containsKey(key)) {
                throw new ServiceException("级联题选项key重复: " + key);
            }
            if (levelIndex.get(level) == null) {
                throw new ServiceException("级联题选项层级不存在: " + level);
            }
            CascadeOption option = new CascadeOption(key, label, level, parent);
            options.add(option);
            optionMap.put(key, option);
        }
        // 第二遍：校验父子关系（不依赖选项中父子声明顺序）
        for (CascadeOption option : options) {
            int idx = levelIndex.get(option.level());
            if (idx > 0) {
                String parent = option.parent();
                if (parent == null || parent.isBlank()) {
                    throw new ServiceException("级联题非首级选项必须指定父级");
                }
                CascadeOption parentOption = optionMap.get(parent);
                if (parentOption == null || levelIndex.get(parentOption.level()) != idx - 1) {
                    throw new ServiceException("级联题父级选项非法: " + parent);
                }
            }
        }
        int minDepth = 1;
        if (schema.has("minDepth") && !schema.get("minDepth").isNull()) {
            if (!schema.get("minDepth").isNumber()) {
                throw new ServiceException("级联题 minDepth 非法");
            }
            minDepth = schema.get("minDepth").asInt();
        }
        if (minDepth < 1 || minDepth > levels.size()) {
            throw new ServiceException("级联题 minDepth 非法");
        }
        boolean requireFullPath = false;
        if (schema.has("requireFullPath") && !schema.get("requireFullPath").isNull()) {
            if (!schema.get("requireFullPath").isBoolean()) {
                throw new ServiceException("级联题 requireFullPath 非法");
            }
            requireFullPath = schema.get("requireFullPath").asBoolean();
        }
        return new CascadeSchema(levels, options, minDepth, requireFullPath);
    }
}
