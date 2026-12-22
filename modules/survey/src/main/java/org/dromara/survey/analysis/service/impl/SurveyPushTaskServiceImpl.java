package org.dromara.survey.analysis.service.impl;

import org.dromara.common.mybatis.core.page.PageQuery;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.survey.support.crud.AbstractCrudService;
import org.dromara.survey.analysis.domain.SurveyPushTask;
import org.dromara.survey.analysis.mapper.SurveyPushTaskMapper;
import org.dromara.survey.analysis.service.ISurveyPushTaskService;
import org.dromara.survey.analysis.service.dto.SurveyPushTaskDto;
import org.springframework.stereotype.Service;
import java.util.List;

/**
 * BI 定时推送任务 服务实现
 */
@Service
public class SurveyPushTaskServiceImpl extends AbstractCrudService<SurveyPushTaskMapper, SurveyPushTask, SurveyPushTaskDto> implements ISurveyPushTaskService {

    public SurveyPushTaskServiceImpl(SurveyPushTaskMapper mapper) {
        super(mapper, SurveyPushTask.class, SurveyPushTaskDto.class);
    }
}
