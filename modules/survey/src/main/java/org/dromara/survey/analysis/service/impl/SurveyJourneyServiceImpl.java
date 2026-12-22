package org.dromara.survey.analysis.service.impl;

import org.dromara.common.mybatis.core.page.PageQuery;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.survey.support.crud.AbstractCrudService;
import org.dromara.survey.analysis.domain.SurveyJourney;
import org.dromara.survey.analysis.mapper.SurveyJourneyMapper;
import org.dromara.survey.analysis.service.ISurveyJourneyService;
import org.dromara.survey.analysis.service.dto.SurveyJourneyDto;
import org.springframework.stereotype.Service;
import java.util.List;

/**
 * 患者旅程 服务实现
 */
@Service
public class SurveyJourneyServiceImpl extends AbstractCrudService<SurveyJourneyMapper, SurveyJourney, SurveyJourneyDto> implements ISurveyJourneyService {

    public SurveyJourneyServiceImpl(SurveyJourneyMapper mapper) {
        super(mapper, SurveyJourney.class, SurveyJourneyDto.class);
    }
}
