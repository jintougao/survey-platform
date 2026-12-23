package org.dromara.survey.analysis.service.impl;

import org.dromara.survey.support.crud.AbstractCrudService;
import org.dromara.survey.analysis.domain.SurveyPushLog;
import org.dromara.survey.analysis.mapper.SurveyPushLogMapper;
import org.dromara.survey.analysis.service.ISurveyPushLogService;
import org.dromara.survey.analysis.domain.dto.SurveyPushLogDto;
import org.springframework.stereotype.Service;

/**
 * BI 推送日志 服务实现
 */
@Service
public class SurveyPushLogServiceImpl extends AbstractCrudService<SurveyPushLogMapper, SurveyPushLog, SurveyPushLogDto> implements ISurveyPushLogService {

    /**
     * 构造推送日志 CRUD 服务
     */
    public SurveyPushLogServiceImpl(SurveyPushLogMapper mapper) {
        super(mapper, SurveyPushLog.class, SurveyPushLogDto.class);
    }
}
