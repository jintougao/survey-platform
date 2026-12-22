package org.dromara.common.cache.utils;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;

/**
 * 本地缓存工具类(进程内内存实现 不依赖外部缓存中间件)
 * <p>
 * 支持键值存取、过期时间、原子占位、按模式扫描与删除
 * <p>
 * 仅适用于单机部署 应用重启后缓存数据会丢失
 *
 * @author Lion Li
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@SuppressWarnings({"unchecked", "rawtypes"})
public class LocalCacheUtils {

    private static final long NEVER_EXPIRE = Long.MAX_VALUE;

    private static final ConcurrentHashMap<String, Entry> STORE = new ConcurrentHashMap<>();

    private static final ScheduledExecutorService CLEANER = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread thread = new Thread(r, "local-cache-cleaner");
        thread.setDaemon(true);
        return thread;
    });

    private static volatile LocalCacheKeyMapper keyMapper = LocalCacheKeyMapper.IDENTITY;

    static {
        CLEANER.scheduleWithFixedDelay(LocalCacheUtils::cleanUp, 60, 60, TimeUnit.SECONDS);
    }

    /**
     * 设置 key 映射器(多租户模块启动时注册)
     */
    public static void setKeyMapper(LocalCacheKeyMapper mapper) {
        keyMapper = mapper == null ? LocalCacheKeyMapper.IDENTITY : mapper;
    }

    private static String map(String key) {
        if (key == null) {
            return null;
        }
        return keyMapper.mapKey(key);
    }

    private record Entry(Object value, long expireAtNanos) {}

    private static boolean isExpired(Entry entry, long now) {
        return entry.expireAtNanos != NEVER_EXPIRE && now >= entry.expireAtNanos;
    }

    private static long durationToNanos(Duration duration) {
        if (duration == null) {
            return 0;
        }
        try {
            return duration.toNanos();
        } catch (ArithmeticException e) {
            return NEVER_EXPIRE;
        }
    }

    private static long expireAtNanos(long now, long ttl) {
        if (ttl <= 0) {
            return NEVER_EXPIRE;
        }
        long expireAt = now + ttl;
        return expireAt < now ? NEVER_EXPIRE : expireAt;
    }

    private static Entry getAliveEntry(String key) {
        if (key == null) {
            return null;
        }
        Entry entry = STORE.get(key);
        if (entry == null) {
            return null;
        }
        if (isExpired(entry, System.nanoTime())) {
            STORE.remove(key, entry);
            return null;
        }
        return entry;
    }

    /**
     * 缓存基本的对象，Integer、String、实体类等(永不过期)
     */
    public static <T> void setCacheObject(final String key, final T value) {
        setCacheObject(key, value, false);
    }

    /**
     * 缓存基本的对象，保留当前对象 TTL 有效期
     *
     * @param key       缓存的键值
     * @param value     缓存的值
     * @param isSaveTtl 是否保留TTL有效期(例如: set之前ttl剩余90 set之后还是为90)
     */
    public static <T> void setCacheObject(final String key, final T value, final boolean isSaveTtl) {
        String mappedKey = map(key);
        if (mappedKey == null) {
            return;
        }
        if (isSaveTtl) {
            long now = System.nanoTime();
            STORE.compute(mappedKey, (k, old) -> {
                if (old != null && !isExpired(old, now)) {
                    return new Entry(value, old.expireAtNanos());
                }
                return new Entry(value, NEVER_EXPIRE);
            });
        } else {
            STORE.put(mappedKey, new Entry(value, NEVER_EXPIRE));
        }
    }

    /**
     * 缓存基本的对象，并设置过期时间
     */
    public static <T> void setCacheObject(final String key, final T value, final Duration duration) {
        String mappedKey = map(key);
        if (mappedKey == null) {
            return;
        }
        long ttl = durationToNanos(duration);
        STORE.put(mappedKey, new Entry(value, expireAtNanos(System.nanoTime(), ttl)));
    }

    /**
     * 如果不存在则设置 并返回 true 如果存在则返回 false
     */
    public static <T> boolean setObjectIfAbsent(final String key, final T value, final Duration duration) {
        String mappedKey = map(key);
        if (mappedKey == null) {
            return false;
        }
        long ttl = durationToNanos(duration);
        long expireAt = expireAtNanos(System.nanoTime(), ttl);
        AtomicBoolean inserted = new AtomicBoolean(false);
        STORE.compute(mappedKey, (k, old) -> {
            if (old != null && !isExpired(old, System.nanoTime())) {
                return old;
            }
            inserted.set(true);
            return new Entry(value, expireAt);
        });
        return inserted.get();
    }

    /**
     * 设置有效时间
     *
     * @param key    缓存键
     * @param timeout 超时时间(秒)
     * @return true=设置成功；false=设置失败
     */
    public static boolean expire(final String key, final long timeout) {
        return expire(key, Duration.ofSeconds(timeout));
    }

    /**
     * 设置有效时间
     *
     * @param key      缓存键
     * @param duration 超时时间
     * @return true=设置成功；false=设置失败
     */
    public static boolean expire(final String key, final Duration duration) {
        String mappedKey = map(key);
        if (mappedKey == null) {
            return false;
        }
        long ttl = durationToNanos(duration);
        long now = System.nanoTime();
        AtomicBoolean existed = new AtomicBoolean(false);
        STORE.compute(mappedKey, (k, old) -> {
            if (old == null || isExpired(old, now)) {
                return null;
            }
            existed.set(true);
            if (ttl <= 0) {
                return null;
            }
            return new Entry(old.value(), expireAtNanos(now, ttl));
        });
        return existed.get();
    }

    /**
     * 移除过期时间(永不过期)
     *
     * @param key 缓存键
     * @return true=设置成功；false=key不存在
     */
    public static boolean persist(final String key) {
        String mappedKey = map(key);
        if (mappedKey == null) {
            return false;
        }
        long now = System.nanoTime();
        AtomicBoolean existed = new AtomicBoolean(false);
        STORE.compute(mappedKey, (k, old) -> {
            if (old == null || isExpired(old, now)) {
                return null;
            }
            existed.set(true);
            return new Entry(old.value(), NEVER_EXPIRE);
        });
        return existed.get();
    }

    /**
     * 获得缓存的基本对象
     */
    public static <T> T getCacheObject(final String key) {
        Entry entry = getAliveEntry(map(key));
        return entry == null ? null : (T) entry.value();
    }

    /**
     * 获得key剩余存活时间(单位: 毫秒)
     *
     * @return -2=键不存在 -1=永不过期 其它=剩余毫秒数
     */
    public static long getTimeToLive(final String key) {
        long now = System.nanoTime();
        Entry entry = STORE.get(map(key));
        if (entry == null) {
            return -2;
        }
        if (isExpired(entry, now)) {
            STORE.remove(map(key), entry);
            return -2;
        }
        if (entry.expireAtNanos() == NEVER_EXPIRE) {
            return -1;
        }
        return Math.max(TimeUnit.NANOSECONDS.toMillis(entry.expireAtNanos() - now), 1);
    }

    /**
     * 删除单个对象
     *
     * @return true=键存在且已删除
     */
    public static boolean deleteObject(final String key) {
        String mappedKey = map(key);
        if (mappedKey == null) {
            return false;
        }
        Entry entry = STORE.remove(mappedKey);
        return entry != null && !isExpired(entry, System.nanoTime());
    }

    /**
     * 检查缓存对象是否存在
     */
    public static boolean hasKey(String key) {
        return getAliveEntry(map(key)) != null;
    }

    /**
     * 根据模式(pattern)获取缓存 key 列表 支持 * ? 通配符
     */
    public static Collection<String> keys(final String pattern) {
        if (pattern == null) {
            return new ArrayList<>();
        }
        Pattern regex = globToRegex(map(pattern));
        long now = System.nanoTime();
        List<String> result = new ArrayList<>();
        STORE.forEach((key, entry) -> {
            if (isExpired(entry, now)) {
                STORE.remove(key, entry);
                return;
            }
            if (regex.matcher(key).matches()) {
                result.add(key);
            }
        });
        return result;
    }

    /**
     * 根据模式(pattern)删除缓存 key 支持 * ? 通配符
     */
    public static void deleteKeys(final String pattern) {
        if (pattern == null) {
            return;
        }
        Pattern regex = globToRegex(map(pattern));
        long now = System.nanoTime();
        STORE.forEach((key, entry) -> {
            if (isExpired(entry, now) || regex.matcher(key).matches()) {
                STORE.remove(key, entry);
            }
        });
    }

    /**
     * 当前缓存条目数量
     */
    public static long size() {
        cleanUp();
        return STORE.size();
    }

    private static void cleanUp() {
        try {
            long now = System.nanoTime();
            STORE.forEach((key, entry) -> {
                if (isExpired(entry, now)) {
                    STORE.remove(key, entry);
                }
            });
        } catch (Exception ignore) {
        }
    }

    private static Pattern globToRegex(String glob) {
        StringBuilder sb = new StringBuilder();
        for (char c : glob.toCharArray()) {
            switch (c) {
                case '*' -> sb.append(".*");
                case '?' -> sb.append('.');
                default -> {
                    if ("\\.[]{}()+-^$|".indexOf(c) >= 0) {
                        sb.append('\\');
                    }
                    sb.append(c);
                }
            }
        }
        return Pattern.compile(sb.toString());
    }
}
