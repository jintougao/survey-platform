package org.dromara.survey.engine.question;

import org.dromara.common.core.exception.ServiceException;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 题型处理器注册表：Spring 自动收集 {@code List<QuestionHandler>} → 按 type 建不可变索引
 * <p>重复 type() 启动即失败（§5.1.1 / ADR-13）。</p>
 */
@Component
public class QuestionHandlerRegistry {

    private final Map<Integer, QuestionHandler> handlers;

    /**
     * 构造题型处理器注册表并校验题型不重复注册
     */
    public QuestionHandlerRegistry(List<QuestionHandler> handlerList) {
        Map<Integer, QuestionHandler> index = new LinkedHashMap<>();
        if (handlerList != null) {
            for (QuestionHandler handler : handlerList) {
                QuestionHandler exists = index.putIfAbsent(handler.type(), handler);
                if (exists != null) {
                    throw new IllegalStateException("题型处理器重复注册: type=" + handler.type()
                        + ", handlers=" + exists.getClass().getName() + " / " + handler.getClass().getName());
                }
            }
        }
        this.handlers = Collections.unmodifiableMap(index);
    }

    /**
     * 按题型取值；未注册抛业务异常
     */
    public QuestionHandler get(int type) {
        QuestionHandler handler = handlers.get(type);
        if (handler == null) {
            throw new ServiceException("不支持的题型: " + type);
        }
        return handler;
    }

    /**
     * 获取全部题型处理器
     */
    public Collection<QuestionHandler> all() {
        return handlers.values();
    }

    /**
     * 是否已注册某题型
     */
    public boolean contains(int type) {
        return handlers.containsKey(type);
    }
}
