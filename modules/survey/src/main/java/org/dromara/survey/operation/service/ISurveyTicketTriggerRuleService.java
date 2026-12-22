package org.dromara.survey.operation.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.operation.service.dto.SurveyTicketTriggerRuleDto;

import java.util.List;

/**
 * 建单触发规则 服务
 */
public interface ISurveyTicketTriggerRuleService {

    /** 分页 */
    Page<SurveyTicketTriggerRuleDto> page(SurveyTicketTriggerRuleDto query, PageQuery pageQuery);

    /** 详情 */
    SurveyTicketTriggerRuleDto get(Long id);
    /** 新增 */
    Long save(SurveyTicketTriggerRuleDto dto);

    /** 修改 */
    void update(SurveyTicketTriggerRuleDto dto);

    /** 删除 */
    void remove(List<Long> ids);
}
