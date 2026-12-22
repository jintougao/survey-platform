package org.dromara.survey.analysis.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.analysis.service.dto.SurveyPushLogDto;

import java.util.List;

/**
 * BI 推送日志 服务
 */
public interface ISurveyPushLogService {

    /** 分页 */
    Page<SurveyPushLogDto> page(SurveyPushLogDto query, PageQuery pageQuery);

    /** 详情 */
    SurveyPushLogDto get(Long id);
}
