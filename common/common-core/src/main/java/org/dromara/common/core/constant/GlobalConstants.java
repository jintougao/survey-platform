package org.dromara.common.core.constant;

/**
 * 全局的key常量 (业务无关的key)
 *
 * @author Lion Li
 */
public interface GlobalConstants {

    /**
     * 全局缓存 key (业务无关的key)
     */
    String GLOBAL_CACHE_KEY = "global:";

    /**
     * 验证码缓存 key
     */
    String CAPTCHA_CODE_KEY = GLOBAL_CACHE_KEY + "captcha_codes:";

    /**
     * 防重提交缓存 key
     */
    String REPEAT_SUBMIT_KEY = GLOBAL_CACHE_KEY + "repeat_submit:";

    /**
     * 限流缓存 key
     */
    String RATE_LIMIT_KEY = GLOBAL_CACHE_KEY + "rate_limit:";

    /**
     * 三方认证缓存 key
     */
    String SOCIAL_AUTH_CODE_KEY = GLOBAL_CACHE_KEY + "social_auth_codes:";
}
