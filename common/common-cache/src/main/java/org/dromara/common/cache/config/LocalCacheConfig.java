package org.dromara.common.cache.config;

import org.dromara.common.cache.manager.LocalCacheManager;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;

/**
 * 缓存配置
 *
 * @author Lion Li
 */
@AutoConfiguration
@EnableCaching
public class LocalCacheConfig {

    /**
     * 自定义本地缓存管理器 整合spring-cache
     */
    @Bean
    public CacheManager cacheManager() {
        return new LocalCacheManager();
    }

}
