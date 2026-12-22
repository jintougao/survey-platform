package org.dromara.survey.collect.service.impl;

import org.dromara.survey.support.crud.AbstractCrudService;
import org.dromara.survey.collect.domain.SurveyContactGroup;
import org.dromara.survey.collect.mapper.SurveyContactGroupMapper;
import org.dromara.survey.collect.service.ISurveyContactGroupService;
import org.dromara.survey.collect.domain.dto.SurveyContactGroupDto;
import org.springframework.stereotype.Service;

/**
 * 联系人组 服务实现
 */
@Service
public class SurveyContactGroupServiceImpl extends AbstractCrudService<SurveyContactGroupMapper, SurveyContactGroup, SurveyContactGroupDto> implements ISurveyContactGroupService {

    public SurveyContactGroupServiceImpl(SurveyContactGroupMapper mapper) {
        super(mapper, SurveyContactGroup.class, SurveyContactGroupDto.class);
    }
}
