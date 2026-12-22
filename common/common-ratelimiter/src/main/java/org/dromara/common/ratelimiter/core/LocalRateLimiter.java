package org.dromara.common.ratelimiter.core;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 进程内限流器(固定窗口计数 无外部中间件依赖)
 *
 * @author Lion Li
 */
public class LocalRateLimiter {

    private static final ConcurrentHashMap<String, Window> WINDOWS = new ConcurrentHashMap<>();

    private static final ScheduledExecutorService CLEANER = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread thread = new Thread(r, "local-rate-limiter-cleaner");
        thread.setDaemon(true);
        return thread;
    });

    static {
        CLEANER.scheduleWithFixedDelay(LocalRateLimiter::cleanUp, 60, 60, TimeUnit.SECONDS);
    }

    private static final class Window {
        private final long rate;
        private final long intervalNanos;
        private final long idleTimeoutNanos;
        private volatile long windowStartNanos;
        private volatile long used;
        private volatile long lastAccessNanos;

        private Window(long rate, long intervalNanos, long idleTimeoutNanos, long now) {
            this.rate = rate;
            this.intervalNanos = intervalNanos;
            this.idleTimeoutNanos = idleTimeoutNanos;
            this.windowStartNanos = now;
            this.used = 0;
            this.lastAccessNanos = now;
        }
    }

    /**
     * 尝试获取一个令牌
     *
     * @param key          限流key
     * @param rate         窗口内允许的最大请求数
     * @param rateInterval 窗口时间(秒)
     * @param timeout      空闲超时时间(秒) 超过后清理限流状态
     * @return 剩余可用令牌数 -1 表示失败
     */
    public static long tryAcquire(String key, int rate, int rateInterval, int timeout) {
        if (rate <= 0 || rateInterval <= 0) {
            return -1;
        }
        long now = System.nanoTime();
        long intervalNanos = TimeUnit.SECONDS.toNanos(rateInterval);
        long idleTimeoutNanos = timeout > 0 ? TimeUnit.SECONDS.toNanos(timeout) : 0;
        AtomicLong result = new AtomicLong(-1);
        WINDOWS.compute(key, (k, window) -> {
            if (window == null || window.rate != rate || window.intervalNanos != intervalNanos) {
                window = new Window(rate, intervalNanos, idleTimeoutNanos, now);
            } else if (now - window.windowStartNanos >= window.intervalNanos) {
                window.windowStartNanos = now;
                window.used = 0;
            }
            window.lastAccessNanos = now;
            if (window.used < rate) {
                window.used++;
                result.set(rate - window.used);
            }
            return window;
        });
        return result.get();
    }

    private static void cleanUp() {
        try {
            long now = System.nanoTime();
            WINDOWS.forEach((key, window) -> {
                if (window.idleTimeoutNanos > 0 && now - window.lastAccessNanos >= window.idleTimeoutNanos) {
                    WINDOWS.remove(key, window);
                }
            });
        } catch (Exception ignore) {
        }
    }
}
