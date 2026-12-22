package org.dromara.common.cache.utils;

/**
 * 本地缓存 key 映射器(用于多租户等场景拼接前缀)
 *
 * @author Lion Li
 */
@FunctionalInterface
public interface LocalCacheKeyMapper {

    LocalCacheKeyMapper IDENTITY = key -> key;

    /**
     * 映射缓存 key
     *
     * @param key 原始 key
     * @return 实际存储 key
     */
    String mapKey(String key);
}
