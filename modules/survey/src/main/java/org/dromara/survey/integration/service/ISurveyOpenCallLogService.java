package org.dromara.survey.integration.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.integration.domain.dto.SurveyOpenCallLogDto;

/**
 * 开放平台调用日志 服务
 */
public interface ISurveyOpenCallLogService {

    /** 分页 */
    Page<SurveyOpenCallLogDto> page(SurveyOpenCallLogDto query, PageQuery pageQuery);

    /** 详情 */
    SurveyOpenCallLogDto get(Long id);
}
