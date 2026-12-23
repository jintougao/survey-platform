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
import org.dromara.survey.engine.question.QuestionSchemaParser;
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
 * 题型 7：矩阵（多行 × 多列量表）
 * <p>答案 JSON：[{"rowKey":"r1","values":["c1"]}]；见 §5.1.3。</p>
 */
@Component
public class MatrixHandler implements QuestionHandler {

    private static final int MAX_SIZE = 50;
    private final QuestionSchemaParser parser;

    private record Axis(String key, String label, BigDecimal score) {
    }

    private record MatrixSchema(String mode, List<Axis> rows, List<Axis> cols) {
    }

    /**
     * 构造矩阵题处理器
     */
    public MatrixHandler(QuestionSchemaParser parser) {
        this.parser = parser;
    }

    /**
     * 题型枚举值
     */
    @Override
    public int type() {
        return 7;
    }

    /**
     * 题型元信息
     */
    @Override
    public QuestionMeta meta() {
        return new QuestionMeta(7, "MATRIX", "矩阵", AnswerKind.JSON, true);
    }

    /**
     * 保存题目时的定义校验
     */
    @Override
    public void validateDefinition(QuestionPayload payload) {
        if (!QuestionSupport.isBlank(payload.options())) {
            throw new ServiceException("矩阵题不支持 options");
        }
        schema(payload);
    }

    /**
     * 提交答卷时的答案校验
     */
    @Override
    public void validateAnswer(QuestionPayload payload, AnswerValue answer) {
        MatrixSchema schema = schema(payload);
        JsonNode node = answer == null ? null : EngineJson.parse(answer.json());
        boolean empty = node == null || !node.isArray() || node.isEmpty();
        if (empty) {
            QuestionSupport.requireAnswered(payload, false, "请完成矩阵题作答");
            return;
        }
        Map<String, Axis> rowMap = index(schema.rows());
        Map<String, Axis> colMap = index(schema.cols());
        Set<String> answeredRows = new LinkedHashSet<>();
        for (JsonNode item : node) {
            if (!item.isObject()) {
                throw new ServiceException("矩阵题答案格式非法");
            }
            String rowKey = EngineJson.text(item, "rowKey");
            if (rowKey == null || !rowMap.containsKey(rowKey)) {
                throw new ServiceException("矩阵题行不存在: " + rowKey);
            }
            if (!answeredRows.add(rowKey)) {
                throw new ServiceException("矩阵题行重复: " + rowKey);
            }
            JsonNode values = item.get("values");
            if (values == null || !values.isArray() || values.isEmpty()) {
                throw new ServiceException("矩阵题请选择答案");
            }
            if ("single".equals(schema.mode()) && values.size() != 1) {
                throw new ServiceException("矩阵题单选模式每行只能选择一个选项");
            }
            Set<String> seen = new LinkedHashSet<>();
            for (JsonNode v : values) {
                String colKey = v.asText();
                if (!colMap.containsKey(colKey)) {
                    throw new ServiceException("矩阵题列不存在: " + colKey);
                }
                if (!seen.add(colKey)) {
                    throw new ServiceException("矩阵题选项重复: " + colKey);
                }
            }
        }
        if (payload.required() && answeredRows.size() < schema.rows().size()) {
            throw new ServiceException("请完成所有行作答");
        }
    }

    /**
     * 统计
     */
    @Override
    public QuestionStatVo stat(QuestionPayload payload, List<AnswerValue> answers) {
        MatrixSchema schema = schema(payload);
        Map<String, Map<String, Long>> cellCounts = new LinkedHashMap<>();
        Map<String, Long> rowAnswered = new LinkedHashMap<>();
        Map<String, BigDecimal> rowScoreSum = new LinkedHashMap<>();
        Map<String, Long> rowScoreCount = new LinkedHashMap<>();
        for (Axis row : schema.rows()) {
            Map<String, Long> counts = new LinkedHashMap<>();
            for (Axis col : schema.cols()) {
                counts.put(col.key(), 0L);
            }
            cellCounts.put(row.key(), counts);
            rowAnswered.put(row.key(), 0L);
            rowScoreSum.put(row.key(), BigDecimal.ZERO);
            rowScoreCount.put(row.key(), 0L);
        }
        Map<String, Axis> colMap = index(schema.cols());
        boolean hasScore = schema.cols().stream().anyMatch(c -> c.score() != null);
        long answered = 0;
        if (answers != null) {
            for (AnswerValue answer : answers) {
                JsonNode node = answer == null ? null : EngineJson.parse(answer.json());
                if (node == null || !node.isArray() || node.isEmpty()) {
                    continue;
                }
                answered++;
                for (JsonNode item : node) {
                    String rowKey = EngineJson.text(item, "rowKey");
                    JsonNode values = item.get("values");
                    if (rowKey == null || !cellCounts.containsKey(rowKey) || values == null || !values.isArray()) {
                        continue;
                    }
                    rowAnswered.merge(rowKey, 1L, Long::sum);
                    BigDecimal scoreSum = BigDecimal.ZERO;
                    int scoreN = 0;
                    for (JsonNode v : values) {
                        String colKey = v.asText();
                        if (cellCounts.get(rowKey).containsKey(colKey)) {
                            cellCounts.get(rowKey).merge(colKey, 1L, Long::sum);
                        }
                        Axis col = colMap.get(colKey);
                        if (hasScore && col != null && col.score() != null) {
                            scoreSum = scoreSum.add(col.score());
                            scoreN++;
                        }
                    }
                    if (hasScore && scoreN > 0) {
                        rowScoreSum.merge(rowKey, scoreSum.divide(BigDecimal.valueOf(scoreN), 4, RoundingMode.HALF_UP), BigDecimal::add);
                        rowScoreCount.merge(rowKey, 1L, Long::sum);
                    }
                }
            }
        }
        QuestionStatVo vo = new QuestionStatVo();
        vo.setQuestionType(7);
        vo.setAnsweredCount(answered);
        List<QuestionStatVo.MatrixStat> stats = new ArrayList<>();
        for (Axis row : schema.rows()) {
            QuestionStatVo.MatrixStat stat = new QuestionStatVo.MatrixStat();
            stat.setRowKey(row.key());
            stat.setRowLabel(row.label());
            stat.setAnswerCount(rowAnswered.get(row.key()));
            List<QuestionStatVo.MatrixCell> cells = new ArrayList<>();
            for (Axis col : schema.cols()) {
                QuestionStatVo.MatrixCell cell = new QuestionStatVo.MatrixCell();
                cell.setColKey(col.key());
                cell.setColLabel(col.label());
                cell.setCount(cellCounts.get(row.key()).get(col.key()));
                cells.add(cell);
            }
            stat.setCells(cells);
            long scoreCount = rowScoreCount.get(row.key());
            if (hasScore && scoreCount > 0) {
                stat.setAvgScore(rowScoreSum.get(row.key()).divide(BigDecimal.valueOf(scoreCount), 2, RoundingMode.HALF_UP));
            }
            stats.add(stat);
        }
        vo.setMatrixStats(stats);
        return vo;
    }

    /**
     * 回显
     */
    @Override
    public AnswerRenderVo render(QuestionPayload payload, AnswerValue answer, RenderContext ctx) {
        MatrixSchema schema = schema(payload);
        Map<String, Axis> rowMap = index(schema.rows());
        Map<String, Axis> colMap = index(schema.cols());
        AnswerRenderVo vo = new AnswerRenderVo();
        JsonNode node = answer == null ? null : EngineJson.parse(answer.json());
        List<String> parts = new ArrayList<>();
        Map<String, Object> data = new LinkedHashMap<>();
        if (node != null && node.isArray()) {
            for (JsonNode item : node) {
                String rowKey = EngineJson.text(item, "rowKey");
                Axis row = rowMap.get(rowKey);
                if (row == null) {
                    continue;
                }
                List<String> colLabels = new ArrayList<>();
                JsonNode values = item.get("values");
                if (values != null && values.isArray()) {
                    for (JsonNode v : values) {
                        Axis col = colMap.get(v.asText());
                        String label = col == null ? v.asText() : col.label();
                        if (ctx != null && ctx.localizer() != null) {
                            label = ctx.localizer().localize(ctx.lang(), label);
                        }
                        colLabels.add(label);
                    }
                }
                parts.add(row.label() + "：" + String.join("/", colLabels));
                data.put(rowKey, colLabels);
            }
        }
        vo.setDisplayText(String.join("；", parts));
        vo.setData(data);
        return vo;
    }

    /**
     * 解析并校验矩阵题 schema
     */
    private MatrixSchema schema(QuestionPayload payload) {
        JsonNode schema = parser.parse(payload.optionsSchema());
        if (!schema.isObject()) {
            throw new ServiceException("矩阵题必须配置 optionsSchema");
        }
        String mode = EngineJson.text(schema, "mode");
        if (mode == null || mode.isBlank()) {
            mode = "single";
        }
        if (!"single".equals(mode) && !"multi".equals(mode)) {
            throw new ServiceException("矩阵题 mode 仅支持 single / multi");
        }
        List<Axis> rows = axes(schema.get("rows"), "行");
        List<Axis> cols = axes(schema.get("cols"), "列");
        if (cols.size() < 2) {
            throw new ServiceException("矩阵题至少需要2列");
        }
        return new MatrixSchema(mode, rows, cols);
    }

    /**
     * 解析矩阵行轴或列轴定义
     */
    private List<Axis> axes(JsonNode node, String name) {
        if (node == null || !node.isArray() || node.isEmpty()) {
            throw new ServiceException("矩阵题必须配置" + name);
        }
        if (node.size() > MAX_SIZE) {
            throw new ServiceException("矩阵题" + name + "数量不能超过" + MAX_SIZE);
        }
        List<Axis> list = new ArrayList<>();
        Set<String> keys = new LinkedHashSet<>();
        for (JsonNode item : node) {
            if (!item.isObject()) {
                throw new ServiceException("矩阵题" + name + "格式非法");
            }
            String key = EngineJson.text(item, "key");
            if (key == null || !key.matches("[A-Za-z0-9_]{1,32}")) {
                throw new ServiceException("矩阵题" + name + "key非法");
            }
            if (!keys.add(key)) {
                throw new ServiceException("矩阵题" + name + "key重复: " + key);
            }
            String label = EngineJson.text(item, "label");
            if (label == null || label.isBlank()) {
                throw new ServiceException("矩阵题" + name + "文案不能为空");
            }
            BigDecimal score = null;
            if (item.has("score") && !item.get("score").isNull()) {
                if (!item.get("score").isNumber()) {
                    throw new ServiceException("矩阵题分值非法");
                }
                score = item.get("score").decimalValue();
            }
            list.add(new Axis(key, label, score));
        }
        return list;
    }

    /**
     * 将矩阵轴按 key 建立索引
     */
    private Map<String, Axis> index(List<Axis> axes) {
        Map<String, Axis> map = new LinkedHashMap<>();
        for (Axis axis : axes) {
            map.put(axis.key(), axis);
        }
        return map;
    }
}
