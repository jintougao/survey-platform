package org.dromara.system.controller.monitor;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.cache.utils.LocalCacheUtils;
import org.dromara.common.core.domain.R;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * 缓存监控
 *
 * @author Lion Li
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/monitor/cache")
public class CacheController {

    private final CacheManager cacheManager;

    /**
     * 获取缓存监控列表
     */
    @SaCheckPermission("monitor:cache:list")
    @GetMapping()
    public R<CacheListInfoVo> getInfo() {
        Properties info = new Properties();
        Runtime runtime = Runtime.getRuntime();
        info.setProperty("cache_mode", "local");
        info.setProperty("cache_names", String.valueOf(cacheManager.getCacheNames().size()));
        info.setProperty("local_cache_size", String.valueOf(LocalCacheUtils.size()));
        info.setProperty("jvm_version", System.getProperty("java.version"));
        info.setProperty("jvm_vendor", System.getProperty("java.vendor"));
        info.setProperty("jvm_uptime", String.valueOf(ManagementFactory.getRuntimeMXBean().getUptime()));
        info.setProperty("jvm_used_memory", String.valueOf(runtime.totalMemory() - runtime.freeMemory()));
        info.setProperty("jvm_max_memory", String.valueOf(runtime.maxMemory()));
        info.setProperty("available_processors", String.valueOf(runtime.availableProcessors()));
        info.setProperty("thread_count", String.valueOf(ManagementFactory.getThreadMXBean().getThreadCount()));

        List<Map<String, String>> pieList = new ArrayList<>();
        for (String cacheName : cacheManager.getCacheNames()) {
            Cache cache = cacheManager.getCache(cacheName);
            if (cache == null) {
                continue;
            }
            Map<String, String> data = new HashMap<>(2);
            data.put("name", cacheName);
            Object nativeCache = cache.getNativeCache();
            if (nativeCache instanceof com.github.benmanes.caffeine.cache.Cache<?, ?> caffeineCache) {
                data.put("value", String.valueOf(caffeineCache.estimatedSize()));
            } else {
                data.put("value", "0");
            }
            pieList.add(data);
        }
        return R.ok(new CacheListInfoVo(info, LocalCacheUtils.size(), pieList));
    }

    /**
     * 缓存监控列表信息
     *
     * @param info         信息
     * @param dbSize       缓存键数量
     * @param commandStats 缓存组统计
     */
    public record CacheListInfoVo(Properties info, Long dbSize, List<Map<String, String>> commandStats) {}

}
