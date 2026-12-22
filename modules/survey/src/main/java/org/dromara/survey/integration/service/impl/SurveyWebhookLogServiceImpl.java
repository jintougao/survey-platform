package org.dromara.survey.integration.service.impl;

import org.dromara.common.mybatis.core.page.PageQuery;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.survey.support.crud.AbstractCrudService;
import org.dromara.survey.integration.domain.SurveyWebhookLog;
import org.dromara.survey.integration.mapper.SurveyWebhookLogMapper;
import org.dromara.survey.integration.service.ISurveyWebhookLogService;
import org.dromara.survey.integration.service.dto.SurveyWebhookLogDto;
import org.springframework.stereotype.Service;
import java.util.List;

/**
 * Webhook 推送日志 服务实现
 */
@Service
public class SurveyWebhookLogServiceImpl extends AbstractCrudService<SurveyWebhookLogMapper, SurveyWebhookLog, SurveyWebhookLogDto> implements ISurveyWebhookLogService {

    public SurveyWebhookLogServiceImpl(SurveyWebhookLogMapper mapper) {
        super(mapper, SurveyWebhookLog.class, SurveyWebhookLogDto.class);
    }
}
