package org.dromara.survey.collect.service.impl;

import org.dromara.common.mybatis.core.page.PageQuery;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.survey.support.crud.AbstractCrudService;
import org.dromara.survey.collect.domain.SurveyDeliveryRule;
import org.dromara.survey.collect.mapper.SurveyDeliveryRuleMapper;
import org.dromara.survey.collect.service.ISurveyDeliveryRuleService;
import org.dromara.survey.collect.service.dto.SurveyDeliveryRuleDto;
import org.springframework.stereotype.Service;
import java.util.List;

/**
 * 投放触发规则 服务实现
 */
@Service
public class SurveyDeliveryRuleServiceImpl extends AbstractCrudService<SurveyDeliveryRuleMapper, SurveyDeliveryRule, SurveyDeliveryRuleDto> implements ISurveyDeliveryRuleService {

    public SurveyDeliveryRuleServiceImpl(SurveyDeliveryRuleMapper mapper) {
        super(mapper, SurveyDeliveryRule.class, SurveyDeliveryRuleDto.class);
    }
}
