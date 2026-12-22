package org.dromara.survey.collect.service.impl;

import org.dromara.common.mybatis.core.page.PageQuery;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.survey.support.crud.AbstractCrudService;
import org.dromara.survey.collect.domain.SurveyContact;
import org.dromara.survey.collect.mapper.SurveyContactMapper;
import org.dromara.survey.collect.service.ISurveyContactService;
import org.dromara.survey.collect.service.dto.SurveyContactDto;
import org.springframework.stereotype.Service;
import java.util.List;

/**
 * 联系人名单 服务实现
 */
@Service
public class SurveyContactServiceImpl extends AbstractCrudService<SurveyContactMapper, SurveyContact, SurveyContactDto> implements ISurveyContactService {

    public SurveyContactServiceImpl(SurveyContactMapper mapper) {
        super(mapper, SurveyContact.class, SurveyContactDto.class);
    }
}
