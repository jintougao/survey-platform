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

    /**
     * 提交频控校验（IP 20次/分、主体 5次/分与 30次/时）
     */
    public void checkSubmit(String ip, String subject) {
        check("submit:ip:" + ip, 20, 60_000L, "提交过于频繁，请稍后再试");
        check("submit:subject:" + subject, 5, 60_000L, "提交过于频繁，请稍后再试");
        check("submit:subject:h:" + subject, 30, 3_600_000L, "提交过于频繁，请稍后再试");
    }

    /**
     * 草稿保存频控校验（主体 30次/分）
     */
    public void checkDraft(String subject) {
        check("draft:" + subject, 30, 60_000L, "操作过于频繁，请稍后再试");
    }

    /**
     * 按维度统计固定时间窗内的访问次数，超限时抛出 429 异常
     */
    private void check(String dimension, int limit, long windowMs, String message) {
        long now = System.currentTimeMillis();
        // 固定窗口：按窗口时长对齐起点，将同一窗口内的访问聚合到同一计数桶
        long windowStart = now - (now % windowMs);
        String key = dimension + ":" + windowStart;
        if (counters.size() > 20_000) {
            // 清理所有已过期窗口的计数桶（最长窗口为 1 小时；桶起始时间早于 1 小时前的不会再被命中）
            long expireBefore = now - 3_600_000L;
            counters.keySet().removeIf(k -> {
                int idx = k.lastIndexOf(':');
                if (idx < 0) {
                    return true;
                }
                try {
                    return Long.parseLong(k.substring(idx + 1)) < expireBefore;
                } catch (NumberFormatException e) {
                    return true;
                }
            });
        }
        // 计数桶原子自增，超过阈值抛出 429 异常
        int count = counters.computeIfAbsent(key, k -> new AtomicInteger()).incrementAndGet();
        if (count > limit) {
            throw new ServiceException(message, 429);
        }
    }
}
