package org.dromara.survey.collect.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.collect.service.dto.SurveyDeliveryRuleDto;

import java.util.List;

/**
 * 投放触发规则 服务
 */
public interface ISurveyDeliveryRuleService {

    /** 分页 */
    Page<SurveyDeliveryRuleDto> page(SurveyDeliveryRuleDto query, PageQuery pageQuery);

    /** 详情 */
    SurveyDeliveryRuleDto get(Long id);
    /** 新增 */
    Long save(SurveyDeliveryRuleDto dto);

    /** 修改 */
    void update(SurveyDeliveryRuleDto dto);

    /** 删除 */
    void remove(List<Long> ids);
}
