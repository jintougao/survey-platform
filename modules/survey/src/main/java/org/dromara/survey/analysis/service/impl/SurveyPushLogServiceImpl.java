package org.dromara.survey.analysis.service.impl;

import org.dromara.common.mybatis.core.page.PageQuery;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.survey.support.crud.AbstractCrudService;
import org.dromara.survey.analysis.domain.SurveyPushLog;
import org.dromara.survey.analysis.mapper.SurveyPushLogMapper;
import org.dromara.survey.analysis.service.ISurveyPushLogService;
import org.dromara.survey.analysis.service.dto.SurveyPushLogDto;
import org.springframework.stereotype.Service;
import java.util.List;

/**
 * BI 推送日志 服务实现
 */
@Service
public class SurveyPushLogServiceImpl extends AbstractCrudService<SurveyPushLogMapper, SurveyPushLog, SurveyPushLogDto> implements ISurveyPushLogService {

    public SurveyPushLogServiceImpl(SurveyPushLogMapper mapper) {
        super(mapper, SurveyPushLog.class, SurveyPushLogDto.class);
    }
}
