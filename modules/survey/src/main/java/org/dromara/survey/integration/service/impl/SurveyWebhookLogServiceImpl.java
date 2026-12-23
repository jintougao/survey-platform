package org.dromara.survey.integration.service.impl;

import org.dromara.survey.support.crud.AbstractCrudService;
import org.dromara.survey.integration.domain.SurveyWebhookLog;
import org.dromara.survey.integration.mapper.SurveyWebhookLogMapper;
import org.dromara.survey.integration.service.ISurveyWebhookLogService;
import org.dromara.survey.integration.domain.dto.SurveyWebhookLogDto;
import org.springframework.stereotype.Service;

/**
 * Webhook 推送日志 服务实现
 */
@Service
public class SurveyWebhookLogServiceImpl extends AbstractCrudService<SurveyWebhookLogMapper, SurveyWebhookLog, SurveyWebhookLogDto> implements ISurveyWebhookLogService {

    /**
     * 构造 Webhook 投递日志 CRUD 服务
     */
    public SurveyWebhookLogServiceImpl(SurveyWebhookLogMapper mapper) {
        super(mapper, SurveyWebhookLog.class, SurveyWebhookLogDto.class);
    }
}
