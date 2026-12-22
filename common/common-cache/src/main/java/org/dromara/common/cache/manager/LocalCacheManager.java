package org.dromara.common.cache.manager;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.boot.convert.DurationStyle;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.transaction.TransactionAwareCacheDecorator;
import org.springframework.util.StringUtils;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeUnit;

/**
 * 基于 Caffeine 的进程内 Spring CacheManager
 * <p>
 * 重写 cacheName 处理方法 支持多参数 cacheName#ttl#maxIdleTime#maxSize
 *
 * @author Lion Li
 */
public class LocalCacheManager implements CacheManager {

    private boolean dynamic = true;

    private boolean allowNullValues = true;

    private boolean transactionAware = true;

    Map<String, CacheConfig> configMap = new ConcurrentHashMap<>();
    ConcurrentMap<String, Cache> instanceMap = new ConcurrentHashMap<>();

    public LocalCacheManager() {
    }

    /**
     * 定义是否允许存储 {@code null} 值
     */
    public void setAllowNullValues(boolean allowNullValues) {
        this.allowNullValues = allowNullValues;
    }

    /**
     * 定义缓存是否感知 Spring 事务
     * 如果为 {@code true} 则 put/evict 只在事务成功提交后执行
     */
    public void setTransactionAware(boolean transactionAware) {
        this.transactionAware = transactionAware;
    }

    /**
     * 定义固定缓存名称集合
     */
    public void setCacheNames(Collection<String> names) {
        if (names != null) {
            for (String name : names) {
                getCache(name);
            }
            dynamic = false;
        } else {
            dynamic = true;
        }
    }

    @Override
    public Cache getCache(String name) {
        // 重写 cacheName 支持多参数
        String[] array = StringUtils.delimitedListToStringArray(name, "#");
        String cacheName = array[0];

        Cache cache = instanceMap.get(cacheName);
        if (cache != null) {
            return cache;
        }
        if (!dynamic) {
            return null;
        }

        CacheConfig config = configMap.computeIfAbsent(cacheName, k -> new CacheConfig());
        if (array.length > 1) {
            config.setTtl(DurationStyle.detectAndParse(array[1]).toMillis());
        }
        if (array.length > 2) {
            config.setMaxIdleTime(DurationStyle.detectAndParse(array[2]).toMillis());
        }
        if (array.length > 3) {
            config.setMaxSize(Integer.parseInt(array[3]));
        }

        cache = createCache(cacheName, config);
        Cache oldCache = instanceMap.putIfAbsent(cacheName, cache);
        if (oldCache != null) {
            cache = oldCache;
        }
        return cache;
    }

    private Cache createCache(String name, CacheConfig config) {
        Caffeine<Object, Object> builder = Caffeine.newBuilder();
        if (config.getTtl() > 0) {
            builder.expireAfterWrite(config.getTtl(), TimeUnit.MILLISECONDS);
        }
        if (config.getMaxIdleTime() > 0) {
            builder.expireAfterAccess(config.getMaxIdleTime(), TimeUnit.MILLISECONDS);
        }
        if (config.getMaxSize() > 0) {
            builder.maximumSize(config.getMaxSize());
        }
        com.github.benmanes.caffeine.cache.Cache<Object, Object> caffeineCache = builder.build();
        Cache cache = new LocalSpringCache(name, caffeineCache, allowNullValues);
        if (transactionAware) {
            cache = new TransactionAwareCacheDecorator(cache);
        }
        return cache;
    }

    @Override
    public Collection<String> getCacheNames() {
        return Collections.unmodifiableSet(configMap.keySet());
    }

    public static class CacheConfig {

        private long ttl;

        private long maxIdleTime;

        private long maxSize;

        public long getTtl() {
            return ttl;
        }

        public void setTtl(long ttl) {
            this.ttl = ttl;
        }

        public long getMaxIdleTime() {
            return maxIdleTime;
        }

        public void setMaxIdleTime(long maxIdleTime) {
            this.maxIdleTime = maxIdleTime;
        }

        public long getMaxSize() {
            return maxSize;
        }

        public void setMaxSize(long maxSize) {
            this.maxSize = maxSize;
        }
    }
}
