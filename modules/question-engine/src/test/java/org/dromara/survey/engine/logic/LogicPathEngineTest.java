package org.dromara.survey.engine.logic;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.dromara.survey.engine.param.ParamContext;
import org.dromara.survey.engine.question.AnswerValue;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * LogicPathEngine 同构断言：以 docs/test-vectors/logic-recalc-vectors.json 全量用例校验
 * <p>见《问卷题目架构设计》§5.16 / §10 T79。</p>
 */
@Tag("dev")
class LogicPathEngineTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Test
    void allVectorsMatch() throws Exception {
        File file = locateVectors();
        JsonNode root = MAPPER.readTree(file);
        JsonNode cases = root.get("cases");
        Assertions.assertTrue(cases != null && cases.size() > 0, "测试向量为空");
        ParamContext paramCtx = new ParamContext("PUBLIC", null, null, null, null, Map.of());
        for (JsonNode c : cases) {
            String id = c.get("id").asText();
            List<LogicQuestion> questions = new ArrayList<>();
            Map<Long, Integer> idToNo = new HashMap<>();
            for (JsonNode q : c.get("questions")) {
                long qid = q.get("id").asLong();
                int no = q.get("questionNo").asInt();
                idToNo.put(qid, no);
                List<String> keys = new ArrayList<>();
                JsonNode options = q.get("options");
                if (options != null && options.isArray()) {
                    for (JsonNode opt : options) {
                        keys.add(opt.isObject() ? opt.get("key").asText() : opt.asText());
                    }
                }
                String ruleJson = q.has("ruleJson") && !q.get("ruleJson").isNull()
                    ? MAPPER.writeValueAsString(q.get("ruleJson")) : null;
                questions.add(new LogicQuestion(qid, no, q.get("questionType").asInt(),
                    q.get("required").asInt() == 1, keys, ruleJson));
            }
            List<LogicRule> rules = new ArrayList<>();
            for (JsonNode r : c.get("logicRules")) {
                List<String> optionKeys = null;
                if (r.has("srcOptionKeys") && r.get("srcOptionKeys").isArray()) {
                    optionKeys = new ArrayList<>();
                    for (JsonNode k : r.get("srcOptionKeys")) {
                        optionKeys.add(k.asText());
                    }
                }
                rules.add(new LogicRule(r.get("ruleType").asInt(),
                    r.has("srcQuestionId") && !r.get("srcQuestionId").isNull() ? r.get("srcQuestionId").asLong() : null,
                    r.has("srcQuestionNo") && !r.get("srcQuestionNo").isNull() ? r.get("srcQuestionNo").asInt() : null,
                    optionKeys,
                    r.has("targetQuestionId") && !r.get("targetQuestionId").isNull() ? r.get("targetQuestionId").asLong() : null,
                    r.has("targetQuestionNo") && !r.get("targetQuestionNo").isNull() ? r.get("targetQuestionNo").asInt() : null,
                    r.has("jumpEndFlag") && r.get("jumpEndFlag").asInt() == 1));
            }
            Map<Integer, AnswerValue> answers = new LinkedHashMap<>();
            JsonNode answerNode = c.get("answers");
            if (answerNode != null && answerNode.isObject()) {
                var it = answerNode.fields();
                while (it.hasNext()) {
                    Map.Entry<String, JsonNode> e = it.next();
                    Integer no = idToNo.get(Long.valueOf(e.getKey()));
                    if (no == null) {
                        continue;
                    }
                    JsonNode a = e.getValue();
                    String options = a.has("options") ? MAPPER.writeValueAsString(a.get("options")) : null;
                    String text = a.has("text") ? a.get("text").asText() : null;
                    BigDecimal rating = a.has("ratingValue") && !a.get("ratingValue").isNull()
                        ? a.get("ratingValue").decimalValue() : null;
                    String json = a.has("json") ? MAPPER.writeValueAsString(a.get("json")) : null;
                    answers.put(no, new AnswerValue(options, text, rating, json));
                }
            }
            LogicPathResult result = LogicPathEngine.recalculate(questions, rules, answers, paramCtx);
            JsonNode expect = c.get("expect");
            Assertions.assertEquals(intList(expect.get("reachedNos")), result.reachedNos(), id + " reachedNos");
            Assertions.assertEquals(intList(expect.get("skippedNos")), result.skippedNos(), id + " skippedNos");
            Assertions.assertEquals(intList(expect.get("hiddenNos")), result.hiddenNos(), id + " hiddenNos");
            Assertions.assertEquals(intList(expect.get("effectiveVisibleNos")), result.effectiveVisibleNos(), id + " effectiveVisibleNos");
            Assertions.assertEquals(intList(expect.get("effectiveRequiredNos")), result.effectiveRequiredNos(), id + " effectiveRequiredNos");
            Assertions.assertEquals(expect.get("jumpEnded").asBoolean(), result.jumpEnded(), id + " jumpEnded");
            Map<Integer, List<String>> expectedPool = new LinkedHashMap<>();
            JsonNode poolNode = expect.get("optionPool");
            if (poolNode != null && poolNode.isObject()) {
                var it = poolNode.fields();
                while (it.hasNext()) {
                    Map.Entry<String, JsonNode> e = it.next();
                    List<String> values = new ArrayList<>();
                    for (JsonNode v : e.getValue()) {
                        values.add(v.asText());
                    }
                    expectedPool.put(Integer.valueOf(e.getKey()), values);
                }
            }
            Assertions.assertEquals(expectedPool, result.optionPoolByQuestion(), id + " optionPool");
        }
    }

    private static List<Integer> intList(JsonNode node) {
        List<Integer> list = new ArrayList<>();
        if (node != null) {
            for (JsonNode item : node) {
                list.add(item.asInt());
            }
        }
        return list;
    }

    private static File locateVectors() {
        File file = new File("../../docs/test-vectors/logic-recalc-vectors.json");
        if (!file.exists()) {
            file = new File("docs/test-vectors/logic-recalc-vectors.json");
        }
        Assertions.assertTrue(file.exists(), "未找到测试向量文件: " + file.getAbsolutePath());
        return file;
    }
}
