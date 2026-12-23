package org.dromara.survey.analysis.service.impl;

import org.dromara.survey.support.crud.AbstractCrudService;
import org.dromara.survey.analysis.domain.SurveyJourney;
import org.dromara.survey.analysis.mapper.SurveyJourneyMapper;
import org.dromara.survey.analysis.service.ISurveyJourneyService;
import org.dromara.survey.analysis.domain.dto.SurveyJourneyDto;
import org.springframework.stereotype.Service;

/**
 * 患者旅程 服务实现
 */
@Service
public class SurveyJourneyServiceImpl extends AbstractCrudService<SurveyJourneyMapper, SurveyJourney, SurveyJourneyDto> implements ISurveyJourneyService {

    /**
     * 构造旅程分析 CRUD 服务
     */
    public SurveyJourneyServiceImpl(SurveyJourneyMapper mapper) {
        super(mapper, SurveyJourney.class, SurveyJourneyDto.class);
    }
}
