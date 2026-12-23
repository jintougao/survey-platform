package org.dromara.survey.engine.question.handler;

import org.dromara.survey.engine.question.QuestionSchemaParser;
import org.springframework.stereotype.Component;

/**
 * 题型 4：下拉选择
 */
@Component
public class DropdownHandler extends AbstractChoiceHandler {

    /**
     * 构造下拉题处理器
     */
    public DropdownHandler(QuestionSchemaParser parser) {
        super(4, "DROPDOWN", "下拉", false, parser);
    }
}
