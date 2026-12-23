package org.dromara.survey.analysis.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.analysis.domain.dto.SurveyMetricDto;

import java.util.List;
import java.util.Map;

/**
 * 指标口径服务
 */
public interface ISurveyMetricService {

    /**
     * 分页查询指标口径
     */
    Page<SurveyMetricDto> page(SurveyMetricDto query, PageQuery pageQuery);

    /**
     * 查询指标口径详情
     */
    SurveyMetricDto get(Long id);

    /**
     * 新增指标口径
     */
    Long save(SurveyMetricDto dto);

    /**
     * 修改指标口径
     */
    void update(SurveyMetricDto dto);

    /**
     * 删除指标口径
     */
    void remove(List<Long> ids);

    /** 按口径即时重算当前值 */
    Map<String, Object> recalc(Long id);
}
