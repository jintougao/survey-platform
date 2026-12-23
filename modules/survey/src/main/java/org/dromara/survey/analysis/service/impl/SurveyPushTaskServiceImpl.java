package org.dromara.survey.analysis.service.impl;

import org.dromara.survey.support.crud.AbstractCrudService;
import org.dromara.survey.analysis.domain.SurveyPushTask;
import org.dromara.survey.analysis.mapper.SurveyPushTaskMapper;
import org.dromara.survey.analysis.service.ISurveyPushTaskService;
import org.dromara.survey.analysis.domain.dto.SurveyPushTaskDto;
import org.springframework.stereotype.Service;

/**
 * BI 定时推送任务 服务实现
 */
@Service
public class SurveyPushTaskServiceImpl extends AbstractCrudService<SurveyPushTaskMapper, SurveyPushTask, SurveyPushTaskDto> implements ISurveyPushTaskService {

    /**
     * 构造推送任务 CRUD 服务
     */
    public SurveyPushTaskServiceImpl(SurveyPushTaskMapper mapper) {
        super(mapper, SurveyPushTask.class, SurveyPushTaskDto.class);
    }
}
