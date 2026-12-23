package org.dromara.survey.engine.question.handler;

import org.springframework.stereotype.Component;

/**
 * 题型 3：长文本（默认上限 2000）
 */
@Component
public class LongTextHandler extends AbstractTextHandler {

    /**
     * 构造长文本题处理器
     */
    public LongTextHandler() {
        super(3, "LONG_TEXT", "长文本", 2000);
    }
}
