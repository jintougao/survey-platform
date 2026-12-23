package org.dromara.survey.engine.question.handler;

import org.dromara.survey.engine.question.QuestionSchemaParser;
import org.springframework.stereotype.Component;

/**
 * 题型 1：多选
 */
@Component
public class MultiChoiceHandler extends AbstractChoiceHandler {

    /**
     * 构造多选题处理器
     */
    public MultiChoiceHandler(QuestionSchemaParser parser) {
        super(1, "MULTI_CHOICE", "多选", true, parser);
    }
}
