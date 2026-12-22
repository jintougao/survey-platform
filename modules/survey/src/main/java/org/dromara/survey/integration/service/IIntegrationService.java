package org.dromara.survey.integration.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.integration.service.dto.SurveyEventRuleDto;
import org.dromara.survey.integration.service.dto.SurveyOpenAppDto;
import org.dromara.survey.integration.service.dto.SurveyWebhookConfigDto;
import org.dromara.survey.integration.service.dto.SurveyWebhookLogDto;

import java.util.List;
import java.util.Map;

/**
 * 集成与开放服务
 */
public interface IIntegrationService {

    Page<SurveyOpenAppDto> appPage(SurveyOpenAppDto query, PageQuery pageQuery);

    Long saveApp(SurveyOpenAppDto dto);

    void updateApp(SurveyOpenAppDto dto);

    void removeApps(List<Long> ids);

    /** 轮换密钥（返回新密钥） */
    String rotateSecret(Long id);

    SurveyWebhookConfigDto getWebhook();

    Long saveWebhook(SurveyWebhookConfigDto dto);

    void testWebhook();

    Page<SurveyWebhookLogDto> webhookLogPage(PageQuery pageQuery);

    Page<SurveyEventRuleDto> eventRulePage(SurveyEventRuleDto query, PageQuery pageQuery);

    Long saveEventRule(SurveyEventRuleDto dto);

    void updateEventRule(SurveyEventRuleDto dto);

    void removeEventRules(List<Long> ids);

    void simulateEventRule(Long id);

    /** 开放平台验签（成功返回应用信息，失败抛业务异常） */
    SurveyOpenAppDto verifyOpenRequest(String appKey, String timestamp, String nonce, String sign,
                                       String body, String path, String method, String clientIp);

    /** 投递 Outbox 待发送事件（写 Webhook 日志并置已发送） */
    int dispatchOutbox();

    Map<String, Object> overview();

    /** 接收业务事件（写 Outbox 待投递） */
    void acceptEvent(String eventCode, String payload);
}
