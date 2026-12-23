package org.dromara.survey.engine.question.handler;

import org.dromara.survey.engine.question.QuestionSchemaParser;
import org.springframework.stereotype.Component;

/**
 * 题型 0：单选
 */
@Component
public class SingleChoiceHandler extends AbstractChoiceHandler {

    /**
     * 构造单选题处理器
     */
    public SingleChoiceHandler(QuestionSchemaParser parser) {
        super(0, "SINGLE_CHOICE", "单选", false, parser);
    }
}
