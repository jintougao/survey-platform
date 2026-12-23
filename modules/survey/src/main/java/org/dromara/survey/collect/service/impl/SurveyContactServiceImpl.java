package org.dromara.survey.collect.service.impl;

import org.dromara.survey.support.crud.AbstractCrudService;
import org.dromara.survey.collect.domain.SurveyContact;
import org.dromara.survey.collect.mapper.SurveyContactMapper;
import org.dromara.survey.collect.service.ISurveyContactService;
import org.dromara.survey.collect.domain.dto.SurveyContactDto;
import org.springframework.stereotype.Service;

/**
 * 联系人名单 服务实现
 */
@Service
public class SurveyContactServiceImpl extends AbstractCrudService<SurveyContactMapper, SurveyContact, SurveyContactDto> implements ISurveyContactService {

    /**
     * 构造联系人 CRUD 服务
     */
    public SurveyContactServiceImpl(SurveyContactMapper mapper) {
        super(mapper, SurveyContact.class, SurveyContactDto.class);
    }
}
