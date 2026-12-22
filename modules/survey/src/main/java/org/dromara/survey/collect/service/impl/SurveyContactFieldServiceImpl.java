package org.dromara.survey.collect.service.impl;

import org.dromara.common.mybatis.core.page.PageQuery;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.survey.support.crud.AbstractCrudService;
import org.dromara.survey.collect.domain.SurveyContactField;
import org.dromara.survey.collect.mapper.SurveyContactFieldMapper;
import org.dromara.survey.collect.service.ISurveyContactFieldService;
import org.dromara.survey.collect.service.dto.SurveyContactFieldDto;
import org.springframework.stereotype.Service;
import java.util.List;

/**
 * 联系人自定义字段 服务实现
 */
@Service
public class SurveyContactFieldServiceImpl extends AbstractCrudService<SurveyContactFieldMapper, SurveyContactField, SurveyContactFieldDto> implements ISurveyContactFieldService {

    public SurveyContactFieldServiceImpl(SurveyContactFieldMapper mapper) {
        super(mapper, SurveyContactField.class, SurveyContactFieldDto.class);
    }
}
