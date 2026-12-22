package org.dromara.survey.analysis.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.analysis.service.dto.SurveyMetricDto;

import java.util.List;
import java.util.Map;

/**
 * 指标口径服务
 */
public interface ISurveyMetricService {

    Page<SurveyMetricDto> page(SurveyMetricDto query, PageQuery pageQuery);

    SurveyMetricDto get(Long id);

    Long save(SurveyMetricDto dto);

    void update(SurveyMetricDto dto);

    void remove(List<Long> ids);

    /** 按口径即时重算当前值 */
    Map<String, Object> recalc(Long id);
}
