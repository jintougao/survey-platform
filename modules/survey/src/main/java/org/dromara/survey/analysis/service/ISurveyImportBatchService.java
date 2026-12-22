package org.dromara.survey.analysis.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.analysis.service.dto.SurveyImportBatchDto;

import java.util.List;

/**
 * 数据导入批次 服务
 */
public interface ISurveyImportBatchService {

    /** 分页 */
    Page<SurveyImportBatchDto> page(SurveyImportBatchDto query, PageQuery pageQuery);

    /** 详情 */
    SurveyImportBatchDto get(Long id);
}
