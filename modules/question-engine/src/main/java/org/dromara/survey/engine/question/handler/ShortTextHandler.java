package org.dromara.survey.engine.question.handler;

import org.springframework.stereotype.Component;

/**
 * 题型 5：短文本（默认上限 200）
 */
@Component
public class ShortTextHandler extends AbstractTextHandler {

    /**
     * 构造短文本题处理器
     */
    public ShortTextHandler() {
        super(5, "SHORT_TEXT", "短文本", 200);
    }
}
