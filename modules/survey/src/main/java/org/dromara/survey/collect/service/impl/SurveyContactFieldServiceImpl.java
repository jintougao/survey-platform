package org.dromara.survey.collect.service.impl;

import org.dromara.survey.support.crud.AbstractCrudService;
import org.dromara.survey.collect.domain.SurveyContactField;
import org.dromara.survey.collect.mapper.SurveyContactFieldMapper;
import org.dromara.survey.collect.service.ISurveyContactFieldService;
import org.dromara.survey.collect.domain.dto.SurveyContactFieldDto;
import org.springframework.stereotype.Service;

/**
 * 联系人自定义字段 服务实现
 */
@Service
public class SurveyContactFieldServiceImpl extends AbstractCrudService<SurveyContactFieldMapper, SurveyContactField, SurveyContactFieldDto> implements ISurveyContactFieldService {

    /**
     * 构造联系人字段 CRUD 服务
     */
    public SurveyContactFieldServiceImpl(SurveyContactFieldMapper mapper) {
        super(mapper, SurveyContactField.class, SurveyContactFieldDto.class);
    }
}
