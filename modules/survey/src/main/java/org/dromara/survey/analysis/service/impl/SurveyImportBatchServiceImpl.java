package org.dromara.survey.analysis.service.impl;

import org.dromara.common.mybatis.core.page.PageQuery;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.survey.support.crud.AbstractCrudService;
import org.dromara.survey.analysis.domain.SurveyImportBatch;
import org.dromara.survey.analysis.mapper.SurveyImportBatchMapper;
import org.dromara.survey.analysis.service.ISurveyImportBatchService;
import org.dromara.survey.analysis.service.dto.SurveyImportBatchDto;
import org.springframework.stereotype.Service;
import java.util.List;

/**
 * 数据导入批次 服务实现
 */
@Service
public class SurveyImportBatchServiceImpl extends AbstractCrudService<SurveyImportBatchMapper, SurveyImportBatch, SurveyImportBatchDto> implements ISurveyImportBatchService {

    public SurveyImportBatchServiceImpl(SurveyImportBatchMapper mapper) {
        super(mapper, SurveyImportBatch.class, SurveyImportBatchDto.class);
    }
}
