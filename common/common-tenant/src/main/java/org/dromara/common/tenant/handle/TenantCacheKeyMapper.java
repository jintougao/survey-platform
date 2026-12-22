package org.dromara.common.tenant.handle;

import com.baomidou.mybatisplus.core.plugins.InterceptorIgnoreHelper;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.cache.utils.LocalCacheKeyMapper;
import org.dromara.common.core.constant.GlobalConstants;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.tenant.helper.TenantHelper;

/**
 * 多租户缓存key前缀处理
 *
 * @author Lion Li
 */
@Slf4j
public class TenantCacheKeyMapper implements LocalCacheKeyMapper {

    @Override
    public String mapKey(String key) {
        if (StringUtils.isBlank(key)) {
            return key;
        }
        try {
            if (InterceptorIgnoreHelper.willIgnoreTenantLine("")) {
                return key;
            }
        } catch (NoClassDefFoundError ignore) {
            // 有些服务不需要mp导致类不存在 忽略即可
        }
        if (StringUtils.contains(key, GlobalConstants.GLOBAL_CACHE_KEY)) {
            return key;
        }
        String tenantId = TenantHelper.getTenantId();
        if (StringUtils.isBlank(tenantId)) {
            log.debug("无法获取有效的租户id -> Null");
            return key;
        }
        if (StringUtils.startsWith(key, tenantId + ":")) {
            // 如果存在则直接返回
            return key;
        }
        return tenantId + ":" + key;
    }

}
