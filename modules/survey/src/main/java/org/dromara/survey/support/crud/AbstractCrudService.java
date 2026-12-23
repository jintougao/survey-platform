package org.dromara.survey.support.crud;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.survey.support.domain.SurveyBaseEntity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 通用 CRUD 服务基类（域内简单资源复用；核心业务流在子类中扩展）
 * <p>入参出参均为 DTO；实体 ↔ DTO 由 MapStruct Plus（{@code @AutoMapper}）编译期生成。</p>
 *
 * @param <M> Mapper（{@code BaseMapperPlus<Entity, Dto>}）
 * @param <E> 实体
 * @param <D> DTO
 */
public abstract class AbstractCrudService<M extends BaseMapperPlus<E, D>, E, D> {

    protected final M baseMapper;
    protected final Class<E> entityClass;
    protected final Class<D> dtoClass;

    /**
     * 构造通用 CRUD 服务
     */
    protected AbstractCrudService(M baseMapper, Class<E> entityClass, Class<D> dtoClass) {
        this.baseMapper = baseMapper;
        this.entityClass = entityClass;
        this.dtoClass = dtoClass;
    }

    /**
     * 通用分页：DTO 中非空字段按等值过滤（含 % 的字符串走 like），主键倒序
     */
    public Page<D> page(D query, PageQuery pageQuery) {
        Page<E> page = baseMapper.selectPage(pageQuery.build(), buildQueryWrapper(query));
        Page<D> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        List<D> records = new ArrayList<>();
        for (E entity : page.getRecords()) {
            records.add(MapstructUtils.convert(entity, dtoClass));
        }
        result.setRecords(records);
        return result;
    }

    /**
     * 按主键查询单条记录并转换为 DTO
     */
    public D get(Long id) {
        E entity = baseMapper.selectById(id);
        return entity == null ? null : MapstructUtils.convert(entity, dtoClass);
    }

    /**
     * 新增记录，自动填充审计字段并返回主键ID
     */
    public Long save(D dto) {
        E entity = MapstructUtils.convert(dto, entityClass);
        if (entity == null) {
            throw new ServiceException("参数转换失败");
        }
        fillCreate(entity);
        baseMapper.insert(entity);
        return extractId(entity);
    }

    /**
     * 按主键更新记录，自动填充更新人与更新时间
     */
    public void update(D dto) {
        E entity = MapstructUtils.convert(dto, entityClass);
        if (entity == null) {
            throw new ServiceException("参数转换失败");
        }
        fillUpdate(entity);
        baseMapper.updateById(entity);
    }

    /**
     * 按主键批量删除记录
     */
    public void remove(List<Long> ids) {
        if (ids != null && !ids.isEmpty()) {
            baseMapper.deleteByIds(ids);
        }
    }

    /**
     * 按 DTO 非空字段构建查询条件（含 % 的字符串走模糊匹配），默认按主键倒序
     */
    protected QueryWrapper<E> buildQueryWrapper(D query) {
        QueryWrapper<E> wrapper = new QueryWrapper<>();
        if (query != null) {
            Map<String, Object> params = BeanUtil.beanToMap(query, false, true);
            params.entrySet().stream()
                .filter(e -> e.getValue() != null && !"".equals(e.getValue()))
                .sorted(Comparator.comparing(Map.Entry::getKey))
                .forEach(e -> {
                    String column = StrUtil.toUnderlineCase(e.getKey());
                    Object value = e.getValue();
                    if (value instanceof String str && str.contains("%")) {
                        wrapper.like(column, str.replace("%", ""));
                    } else {
                        wrapper.eq(column, value);
                    }
                });
        }
        wrapper.orderByDesc("id");
        return wrapper;
    }

    /**
     * 新建时填充 creator/createTime/updater/updateTime 审计字段
     */
    protected void fillCreate(E entity) {
        if (entity instanceof SurveyBaseEntity base) {
            Date now = new Date();
            Long userId = LoginHelper.getUserId();
            base.setCreator(userId);
            base.setCreateTime(now);
            base.setUpdater(userId);
            base.setUpdateTime(now);
        }
    }

    /**
     * 更新时填充 updater/updateTime 审计字段
     */
    protected void fillUpdate(E entity) {
        if (entity instanceof SurveyBaseEntity base) {
            base.setUpdater(LoginHelper.getUserId());
            base.setUpdateTime(new Date());
        }
    }

    /**
     * 反射读取实体主键ID
     */
    protected Long extractId(E entity) {
        try {
            Object id = entityClass.getMethod("getId").invoke(entity);
            return id == null ? null : Long.valueOf(id.toString());
        } catch (Exception e) {
            return null;
        }
    }
}
