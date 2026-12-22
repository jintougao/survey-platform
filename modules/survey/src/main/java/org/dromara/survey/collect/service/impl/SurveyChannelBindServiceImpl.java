package org.dromara.survey.collect.service.impl;

import org.dromara.common.mybatis.core.page.PageQuery;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.survey.support.crud.AbstractCrudService;
import org.dromara.survey.collect.domain.SurveyChannelBind;
import org.dromara.survey.collect.mapper.SurveyChannelBindMapper;
import org.dromara.survey.collect.service.ISurveyChannelBindService;
import org.dromara.survey.collect.service.dto.SurveyChannelBindDto;
import org.springframework.stereotype.Service;
import java.util.List;

/**
 * 渠道承载配置 服务实现
 */
@Service
public class SurveyChannelBindServiceImpl extends AbstractCrudService<SurveyChannelBindMapper, SurveyChannelBind, SurveyChannelBindDto> implements ISurveyChannelBindService {

    public SurveyChannelBindServiceImpl(SurveyChannelBindMapper mapper) {
        super(mapper, SurveyChannelBind.class, SurveyChannelBindDto.class);
    }
}
