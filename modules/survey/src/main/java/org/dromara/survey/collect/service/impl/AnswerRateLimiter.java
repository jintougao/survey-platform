package org.dromara.survey.collect.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 作答频控（进程内固定窗口计数，单实例语义；不依赖 Redis）
 * <p>默认阈值：提交 IP 20/分钟、主体 5/分钟 与 30/小时、草稿主体 30/分钟。</p>
 */
@Component
public class AnswerRateLimiter {

    private final Map<String, AtomicInteger> counters = new ConcurrentHashMap<>();

    public void checkSubmit(String ip, String subject) {
        check("submit:ip:" + ip, 20, 60_000L, "提交过于频繁，请稍后再试");
        check("submit:subject:" + subject, 5, 60_000L, "提交过于频繁，请稍后再试");
        check("submit:subject:h:" + subject, 30, 3_600_000L, "提交过于频繁，请稍后再试");
    }

    public void checkDraft(String subject) {
        check("draft:" + subject, 30, 60_000L, "操作过于频繁，请稍后再试");
    }

    private void check(String dimension, int limit, long windowMs, String message) {
        long now = System.currentTimeMillis();
        long windowStart = now - (now % windowMs);
        String key = dimension + ":" + windowStart;
        if (counters.size() > 20_000) {
            counters.keySet().removeIf(k -> !k.endsWith(":" + windowStart));
        }
        int count = counters.computeIfAbsent(key, k -> new AtomicInteger()).incrementAndGet();
        if (count > limit) {
            throw new ServiceException(message, 429);
        }
    }
}
