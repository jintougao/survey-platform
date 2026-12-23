package org.dromara.survey.collect.service.impl;

import org.dromara.survey.support.crud.AbstractCrudService;
import org.dromara.survey.collect.domain.SurveyChannelBind;
import org.dromara.survey.collect.mapper.SurveyChannelBindMapper;
import org.dromara.survey.collect.service.ISurveyChannelBindService;
import org.dromara.survey.collect.domain.dto.SurveyChannelBindDto;
import org.springframework.stereotype.Service;

/**
 * 渠道承载配置 服务实现
 */
@Service
public class SurveyChannelBindServiceImpl extends AbstractCrudService<SurveyChannelBindMapper, SurveyChannelBind, SurveyChannelBindDto> implements ISurveyChannelBindService {

    /**
     * 构造渠道绑定 CRUD 服务
     */
    public SurveyChannelBindServiceImpl(SurveyChannelBindMapper mapper) {
        super(mapper, SurveyChannelBind.class, SurveyChannelBindDto.class);
    }
}
