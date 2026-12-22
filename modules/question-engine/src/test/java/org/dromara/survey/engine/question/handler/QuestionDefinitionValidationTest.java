package org.dromara.survey.engine.question.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.survey.engine.question.QuestionHandlerRegistry;
import org.dromara.survey.engine.question.QuestionPayload;
import org.dromara.survey.engine.question.QuestionSchemaParser;
import org.dromara.survey.engine.question.QuestionValidator;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

/**
 * 题型 handler 定义校验契约（保存题目时经 QuestionValidator.validateDefinition 分派，单一校验源）
 */
@Tag("dev")
class QuestionDefinitionValidationTest {

    private static final String TWO_OPTIONS =
        "[{\"key\":\"A\",\"label\":\"选项A\"},{\"key\":\"B\",\"label\":\"选项B\"}]";

    private static final QuestionValidator VALIDATOR = buildValidator();

    private static QuestionValidator buildValidator() {
        QuestionSchemaParser parser = new QuestionSchemaParser(new ObjectMapper());
        QuestionHandlerRegistry registry = new QuestionHandlerRegistry(List.of(
            new SingleChoiceHandler(parser), new MultiChoiceHandler(parser), new RatingHandler(parser),
            new LongTextHandler(), new DropdownHandler(parser), new ShortTextHandler(),
            new MultiBlankHandler(), new MatrixHandler(parser), new CascadeHandler(parser),
            new RankingHandler(parser), new FileUploadHandler(parser)));
        return new QuestionValidator(registry);
    }

    private static QuestionPayload payload(int type, String options, String schema, Integer textMaxLength,
                                           Integer ratingMode, boolean required) {
        return new QuestionPayload(type, options, schema, null, null, textMaxLength, required, ratingMode);
    }

    private static void assertRejected(QuestionPayload payload, String messagePart) {
        ServiceException ex = Assertions.assertThrows(ServiceException.class,
            () -> VALIDATOR.validateDefinition(payload));
        Assertions.assertTrue(ex.getMessage().contains(messagePart),
            "期望错误包含「" + messagePart + "」, 实际: " + ex.getMessage());
    }

    @Test
    void choiceDefinition() {
        VALIDATOR.validateDefinition(payload(0, TWO_OPTIONS, null, null, 0, false));
        VALIDATOR.validateDefinition(payload(1, TWO_OPTIONS, null, null, 0, false));
        assertRejected(payload(0, "[{\"key\":\"A\",\"label\":\"唯一\"}]", null, null, 0, false), "至少需要2个选项");
        assertRejected(payload(0, TWO_OPTIONS, "{}", null, 0, false), "不支持 optionsSchema");
        assertRejected(payload(0, TWO_OPTIONS, null, 100, 0, false), "不支持 textMaxLength");
        assertRejected(payload(1, "[{\"key\":\"A\",\"label\":\"x\"},{\"key\":\"A\",\"label\":\"y\"}]", null, null, 0, false),
            "重复");
    }

    @Test
    void textDefinition() {
        VALIDATOR.validateDefinition(payload(3, null, null, null, 0, false));
        VALIDATOR.validateDefinition(payload(5, null, null, 200, 0, false));
        assertRejected(payload(3, "[]", null, null, 0, false), "不支持选项");
        assertRejected(payload(5, null, null, 2001, 0, false), "1~2000");
    }

    @Test
    void ratingNumericDefinition() {
        String schema = "{\"min\":1,\"max\":5,\"step\":1}";
        VALIDATOR.validateDefinition(payload(2, null, schema, null, 0, false));
        assertRejected(payload(2, null, null, null, 0, false), "必须配置 optionsSchema");
        assertRejected(payload(2, null, "{\"min\":5,\"max\":1}", null, 0, false), "最小值必须小于最大值");
        assertRejected(payload(2, null, "{\"min\":1,\"max\":5,\"step\":10}", null, 0, false), "评分步长非法");
        assertRejected(payload(2, TWO_OPTIONS, schema, null, 0, false), "不使用选项");
        assertRejected(payload(2, null, schema, 100, 0, false), "不支持 textMaxLength");
    }

    @Test
    void ratingOptionScaleDefinition() {
        String options = "[{\"key\":\"A\",\"label\":\"满意\",\"score\":5},{\"key\":\"B\",\"label\":\"不满意\",\"score\":1}]";
        VALIDATOR.validateDefinition(payload(2, options, null, null, 1, false));
        assertRejected(payload(2, options, null, null, 2, false), "评分量表模式非法");
        assertRejected(payload(2, "[{\"key\":\"A\",\"label\":\"满意\"},{\"key\":\"B\",\"label\":\"不满意\"}]",
            null, null, 1, false), "评分选项分值无效");
    }

    @Test
    void multiBlankDefinition() {
        String schema = "[{\"subKey\":\"name\",\"type\":\"text\",\"maxLength\":50}]";
        VALIDATOR.validateDefinition(payload(6, null, schema, null, 0, false));
        assertRejected(payload(6, null, schema, 100, 0, false), "不支持 textMaxLength");
        assertRejected(payload(6, null, "[{\"subKey\":\"name\",\"type\":\"date\"}]", null, 0, false), "类型非法");
        assertRejected(payload(6, null, "[{\"subKey\":\"name\"},{\"subKey\":\"name\"}]", null, 0, false), "重复");
    }

    @Test
    void matrixDefinition() {
        String schema = "{\"mode\":\"single\",\"rows\":[{\"key\":\"r1\",\"label\":\"行1\"}],"
            + "\"cols\":[{\"key\":\"c1\",\"label\":\"列1\"},{\"key\":\"c2\",\"label\":\"列2\"}]}";
        VALIDATOR.validateDefinition(payload(7, null, schema, null, 0, false));
        assertRejected(payload(7, null, "{\"rows\":[{\"key\":\"r1\",\"label\":\"行1\"}],"
            + "\"cols\":[{\"key\":\"c1\",\"label\":\"列1\"}]}", null, 0, false), "至少需要2列");
        assertRejected(payload(7, TWO_OPTIONS, schema, null, 0, false), "不支持 options");
    }

    @Test
    void cascadeDefinition() {
        String schema = "{\"levels\":[{\"key\":\"l1\",\"label\":\"一级\"},{\"key\":\"l2\",\"label\":\"二级\"}],"
            + "\"options\":[{\"key\":\"a\",\"label\":\"A\",\"level\":\"l1\"},"
            + "{\"key\":\"b\",\"label\":\"B\",\"level\":\"l2\",\"parent\":\"a\"}],"
            + "\"minDepth\":1,\"requireFullPath\":false}";
        VALIDATOR.validateDefinition(payload(8, null, schema, null, 0, false));
        assertRejected(payload(8, null, schema.replace("\"minDepth\":1", "\"minDepth\":\"x\""), null, 0, false),
            "minDepth 非法");
        assertRejected(payload(8, null, schema.replace("\"requireFullPath\":false", "\"requireFullPath\":\"x\""),
            null, 0, false), "requireFullPath 非法");
        assertRejected(payload(8, null, "{\"levels\":[{\"key\":\"l1\",\"label\":\"一级\"},{\"key\":\"l2\",\"label\":\"二级\"}],"
            + "\"options\":[{\"key\":\"a\",\"label\":\"A\",\"level\":\"l1\"},"
            + "{\"key\":\"b\",\"label\":\"B\",\"level\":\"l2\"}]}", null, 0, false), "父级");
    }

    @Test
    void rankingDefinition() {
        String schema = "{\"allowPartial\":true,\"minRanked\":2}";
        VALIDATOR.validateDefinition(payload(9, TWO_OPTIONS, schema, null, 0, false));
        assertRejected(payload(9, TWO_OPTIONS, schema, 100, 0, false), "不支持 textMaxLength");
        assertRejected(payload(9, TWO_OPTIONS, "{\"allowPartial\":true,\"minRanked\":3}", null, 0, false),
            "minRanked 非法");
    }

    @Test
    void fileDefinition() {
        String schema = "{\"maxCount\":2,\"minCount\":1,\"maxSizeMB\":20,\"accept\":[\"pdf\",\".jpg\"]}";
        VALIDATOR.validateDefinition(payload(10, null, schema, null, 0, true));
        assertRejected(payload(10, null, schema, 100, 0, true), "不支持 textMaxLength");
        assertRejected(payload(10, null, "{\"maxCount\":1,\"accept\":[\"exe\"]}", null, 0, false), "白名单");
        assertRejected(payload(10, null, "{\"maxCount\":1,\"minCount\":0,\"accept\":[\"pdf\"]}", null, 0, true),
            "必答文件题最小上传数须大于等于1");
    }
}
