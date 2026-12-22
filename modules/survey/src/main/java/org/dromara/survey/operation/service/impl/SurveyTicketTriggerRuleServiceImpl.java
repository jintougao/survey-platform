package org.dromara.survey.operation.service.impl;

import org.dromara.common.mybatis.core.page.PageQuery;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.survey.support.crud.AbstractCrudService;
import org.dromara.survey.operation.domain.SurveyTicketTriggerRule;
import org.dromara.survey.operation.mapper.SurveyTicketTriggerRuleMapper;
import org.dromara.survey.operation.service.ISurveyTicketTriggerRuleService;
import org.dromara.survey.operation.service.dto.SurveyTicketTriggerRuleDto;
import org.springframework.stereotype.Service;
import java.util.List;

/**
 * 建单触发规则 服务实现
 */
@Service
public class SurveyTicketTriggerRuleServiceImpl extends AbstractCrudService<SurveyTicketTriggerRuleMapper, SurveyTicketTriggerRule, SurveyTicketTriggerRuleDto> implements ISurveyTicketTriggerRuleService {

    public SurveyTicketTriggerRuleServiceImpl(SurveyTicketTriggerRuleMapper mapper) {
        super(mapper, SurveyTicketTriggerRule.class, SurveyTicketTriggerRuleDto.class);
    }
}
