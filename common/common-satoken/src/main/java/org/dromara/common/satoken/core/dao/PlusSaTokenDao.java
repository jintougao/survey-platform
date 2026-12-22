package org.dromara.common.satoken.core.dao;

import cn.dev33.satoken.dao.auto.SaTokenDaoBySessionFollowObject;
import cn.dev33.satoken.util.SaFoxUtil;
import org.dromara.common.cache.utils.LocalCacheUtils;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Sa-Token持久层接口(使用进程内缓存实现 无外部中间件依赖)
 * <p>
 * SaTokenDaoBySessionFollowObject 是 SaTokenDao 子集简化了session方法处理
 *
 * @author Lion Li
 */
public class PlusSaTokenDao implements SaTokenDaoBySessionFollowObject {

    /**
     * 获取Value，如无返空
     */
    @Override
    public String get(String key) {
        Object o = LocalCacheUtils.getCacheObject(key);
        return (String) o;
    }

    /**
     * 写入Value，并设定存活时间 (单位: 秒)
     */
    @Override
    public void set(String key, String value, long timeout) {
        if (timeout == 0 || timeout <= NOT_VALUE_EXPIRE) {
            return;
        }
        // 判断是否为永不过期
        if (timeout == NEVER_EXPIRE) {
            LocalCacheUtils.setCacheObject(key, value);
        } else {
            LocalCacheUtils.setCacheObject(key, value, Duration.ofSeconds(timeout));
        }
    }

    /**
     * 修修改指定key-value键值对 (过期时间不变)
     */
    @Override
    public void update(String key, String value) {
        if (LocalCacheUtils.hasKey(key)) {
            LocalCacheUtils.setCacheObject(key, value, true);
        }
    }

    /**
     * 删除Value
     */
    @Override
    public void delete(String key) {
        LocalCacheUtils.deleteObject(key);
    }

    /**
     * 获取Value的剩余存活时间 (单位: 秒)
     */
    @Override
    public long getTimeout(String key) {
        long timeout = LocalCacheUtils.getTimeToLive(key);
        // 加1的目的 解决sa-token使用秒 缓存使用纳秒导致1秒的精度问题 手动补偿
        return timeout < 0 ? timeout : timeout / 1000 + 1;
    }

    /**
     * 修改Value的剩余存活时间 (单位: 秒)
     */
    @Override
    public void updateTimeout(String key, long timeout) {
        if (timeout == NEVER_EXPIRE) {
            LocalCacheUtils.persist(key);
        } else if (timeout > 0) {
            LocalCacheUtils.expire(key, timeout);
        } else {
            LocalCacheUtils.deleteObject(key);
        }
    }

    /**
     * 获取Object，如无返空
     */
    @Override
    public Object getObject(String key) {
        return LocalCacheUtils.getCacheObject(key);
    }

    /**
     * 获取 Object (指定反序列化类型)，如无返空
     *
     * @param key 键名称
     * @return object
     */
    @Override
    public <T> T getObject(String key, Class<T> classType) {
        Object o = LocalCacheUtils.getCacheObject(key);
        return classType.isInstance(o) ? classType.cast(o) : null;
    }

    /**
     * 写入Object，并设定存活时间 (单位: 秒)
     */
    @Override
    public void setObject(String key, Object object, long timeout) {
        if (timeout == 0 || timeout <= NOT_VALUE_EXPIRE) {
            return;
        }
        // 判断是否为永不过期
        if (timeout == NEVER_EXPIRE) {
            LocalCacheUtils.setCacheObject(key, object);
        } else {
            LocalCacheUtils.setCacheObject(key, object, Duration.ofSeconds(timeout));
        }
    }

    /**
     * 更新Object (过期时间不变)
     */
    @Override
    public void updateObject(String key, Object object) {
        if (LocalCacheUtils.hasKey(key)) {
            LocalCacheUtils.setCacheObject(key, object, true);
        }
    }

    /**
     * 删除Object
     */
    @Override
    public void deleteObject(String key) {
        LocalCacheUtils.deleteObject(key);
    }

    /**
     * 获取Object的剩余存活时间 (单位: 秒)
     */
    @Override
    public long getObjectTimeout(String key) {
        long timeout = LocalCacheUtils.getTimeToLive(key);
        // 加1的目的 解决sa-token使用秒 缓存使用纳秒导致1秒的精度问题 手动补偿
        return timeout < 0 ? timeout : timeout / 1000 + 1;
    }

    /**
     * 修改Object的剩余存活时间 (单位: 秒)
     */
    @Override
    public void updateObjectTimeout(String key, long timeout) {
        if (timeout == NEVER_EXPIRE) {
            LocalCacheUtils.persist(key);
        } else if (timeout > 0) {
            LocalCacheUtils.expire(key, timeout);
        } else {
            LocalCacheUtils.deleteObject(key);
        }
    }

    /**
     * 搜索数据
     */
    @Override
    public List<String> searchData(String prefix, String keyword, int start, int size, boolean sortType) {
        String keyStr = prefix + "*" + keyword + "*";
        Collection<String> keys = LocalCacheUtils.keys(keyStr);
        List<String> list = new ArrayList<>(keys);
        return SaFoxUtil.searchList(list, start, size, sortType);
    }
}
