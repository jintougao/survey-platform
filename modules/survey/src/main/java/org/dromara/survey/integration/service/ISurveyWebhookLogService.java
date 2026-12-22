package org.dromara.survey.integration.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.integration.domain.dto.SurveyWebhookLogDto;

/**
 * Webhook 推送日志 服务
 */
public interface ISurveyWebhookLogService {

    /** 分页 */
    Page<SurveyWebhookLogDto> page(SurveyWebhookLogDto query, PageQuery pageQuery);

    /** 详情 */
    SurveyWebhookLogDto get(Long id);
}
