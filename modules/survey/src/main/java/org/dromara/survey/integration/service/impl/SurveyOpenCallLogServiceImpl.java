package org.dromara.survey.integration.service.impl;

import org.dromara.survey.support.crud.AbstractCrudService;
import org.dromara.survey.integration.domain.SurveyOpenCallLog;
import org.dromara.survey.integration.mapper.SurveyOpenCallLogMapper;
import org.dromara.survey.integration.service.ISurveyOpenCallLogService;
import org.dromara.survey.integration.domain.dto.SurveyOpenCallLogDto;
import org.springframework.stereotype.Service;

/**
 * 开放平台调用日志 服务实现
 */
@Service
public class SurveyOpenCallLogServiceImpl extends AbstractCrudService<SurveyOpenCallLogMapper, SurveyOpenCallLog, SurveyOpenCallLogDto> implements ISurveyOpenCallLogService {

    /**
     * 构造开放接口调用日志 CRUD 服务
     */
    public SurveyOpenCallLogServiceImpl(SurveyOpenCallLogMapper mapper) {
        super(mapper, SurveyOpenCallLog.class, SurveyOpenCallLogDto.class);
    }
}
