package org.dromara.common.core.config;

import org.dromara.common.core.lock.LocalLockAspect;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * 程序注解配置
 *
 * @author Lion Li
 */
@AutoConfiguration
@EnableAspectJAutoProxy
@EnableAsync(proxyTargetClass = true)
public class ApplicationConfig {

    /**
     * 本地锁切面
     */
    @Bean
    public LocalLockAspect localLockAspect() {
        return new LocalLockAspect();
    }

}
