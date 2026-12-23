package org.dromara.survey.analysis.service.impl;

import org.dromara.survey.support.crud.AbstractCrudService;
import org.dromara.survey.analysis.domain.SurveyImportBatch;
import org.dromara.survey.analysis.mapper.SurveyImportBatchMapper;
import org.dromara.survey.analysis.service.ISurveyImportBatchService;
import org.dromara.survey.analysis.domain.dto.SurveyImportBatchDto;
import org.springframework.stereotype.Service;

/**
 * 数据导入批次 服务实现
 */
@Service
public class SurveyImportBatchServiceImpl extends AbstractCrudService<SurveyImportBatchMapper, SurveyImportBatch, SurveyImportBatchDto> implements ISurveyImportBatchService {

    /**
     * 构造外部数据导入批次 CRUD 服务
     */
    public SurveyImportBatchServiceImpl(SurveyImportBatchMapper mapper) {
        super(mapper, SurveyImportBatch.class, SurveyImportBatchDto.class);
    }
}
