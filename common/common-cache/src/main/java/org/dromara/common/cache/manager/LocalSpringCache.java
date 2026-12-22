package org.dromara.common.cache.manager;

import com.github.benmanes.caffeine.cache.Cache;
import org.springframework.cache.support.SimpleValueWrapper;

import java.util.concurrent.Callable;

/**
 * 基于 Caffeine 的 Spring Cache 实现
 *
 * @author Lion Li
 */
public class LocalSpringCache implements org.springframework.cache.Cache {

    private static final Object NULL_VALUE = new Object();

    private final String name;
    private final Cache<Object, Object> cache;
    private final boolean allowNullValues;

    public LocalSpringCache(String name, Cache<Object, Object> cache, boolean allowNullValues) {
        this.name = name;
        this.cache = cache;
        this.allowNullValues = allowNullValues;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public Object getNativeCache() {
        return cache;
    }

    @Override
    public ValueWrapper get(Object key) {
        Object value = fromStoreValue(cache.getIfPresent(key));
        return value != null ? new SimpleValueWrapper(value) : null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T get(Object key, Class<T> type) {
        Object value = fromStoreValue(cache.getIfPresent(key));
        if (value != null && type != null && !type.isInstance(value)) {
            throw new IllegalStateException("Cached value is not of required type [" + type.getName() + "]: " + value);
        }
        return (T) value;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T get(Object key, Callable<T> valueLoader) {
        Object cacheValue = cache.getIfPresent(key);
        if (cacheValue != null) {
            return (T) fromStoreValue(cacheValue);
        }
        T value;
        try {
            value = valueLoader.call();
        } catch (Exception ex) {
            throw new ValueRetrievalException(key, valueLoader, ex);
        }
        put(key, value);
        return value;
    }

    @Override
    public void put(Object key, Object value) {
        cache.put(key, toStoreValue(value));
    }

    @Override
    public ValueWrapper putIfAbsent(Object key, Object value) {
        Object existing = cache.asMap().putIfAbsent(key, toStoreValue(value));
        return existing != null ? new SimpleValueWrapper(fromStoreValue(existing)) : null;
    }

    @Override
    public void evict(Object key) {
        cache.invalidate(key);
    }

    @Override
    public boolean evictIfPresent(Object key) {
        return cache.asMap().remove(key) != null;
    }

    @Override
    public void clear() {
        cache.invalidateAll();
    }

    @Override
    public boolean invalidate() {
        boolean nonEmpty = !cache.asMap().isEmpty();
        cache.invalidateAll();
        return nonEmpty;
    }

    private Object toStoreValue(Object value) {
        if (value == null) {
            if (!allowNullValues) {
                throw new IllegalArgumentException("Cache '" + name + "' does not allow null values");
            }
            return NULL_VALUE;
        }
        return value;
    }

    private Object fromStoreValue(Object storeValue) {
        return storeValue == NULL_VALUE ? null : storeValue;
    }
}
