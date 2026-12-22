package org.dromara.common.social.config;

import org.dromara.common.social.config.properties.SocialProperties;
import org.dromara.common.social.utils.AuthLocalStateCache;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * Social 配置属性
 * @author thiszhc
 */
@AutoConfiguration
@EnableConfigurationProperties(SocialProperties.class)
public class SocialAutoConfiguration {

    @Bean
    public AuthLocalStateCache authStateCache() {
        return new AuthLocalStateCache();
    }

}
