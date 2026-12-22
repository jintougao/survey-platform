package org.dromara.survey.integration.service.impl;

import org.dromara.common.mybatis.core.page.PageQuery;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.survey.support.crud.AbstractCrudService;
import org.dromara.survey.integration.domain.SurveyOpenCallLog;
import org.dromara.survey.integration.mapper.SurveyOpenCallLogMapper;
import org.dromara.survey.integration.service.ISurveyOpenCallLogService;
import org.dromara.survey.integration.service.dto.SurveyOpenCallLogDto;
import org.springframework.stereotype.Service;
import java.util.List;

/**
 * 开放平台调用日志 服务实现
 */
@Service
public class SurveyOpenCallLogServiceImpl extends AbstractCrudService<SurveyOpenCallLogMapper, SurveyOpenCallLog, SurveyOpenCallLogDto> implements ISurveyOpenCallLogService {

    public SurveyOpenCallLogServiceImpl(SurveyOpenCallLogMapper mapper) {
        super(mapper, SurveyOpenCallLog.class, SurveyOpenCallLogDto.class);
    }
}
