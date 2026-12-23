package org.dromara.survey.integration.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.integration.domain.dto.SurveyEventRuleDto;
import org.dromara.survey.integration.domain.dto.SurveyOpenAppDto;
import org.dromara.survey.integration.domain.dto.SurveyWebhookConfigDto;
import org.dromara.survey.integration.domain.dto.SurveyWebhookLogDto;

import java.util.List;
import java.util.Map;

/**
 * 集成与开放服务
 */
public interface IIntegrationService {

    /**
     * 分页查询开放平台应用
     */
    Page<SurveyOpenAppDto> appPage(SurveyOpenAppDto query, PageQuery pageQuery);

    /**
     * 新建开放平台应用（自动生成 appKey 与 appSecret）
     */
    Long saveApp(SurveyOpenAppDto dto);

    /**
     * 修改开放平台应用（不修改密钥）
     */
    void updateApp(SurveyOpenAppDto dto);

    /**
     * 删除开放平台应用
     */
    void removeApps(List<Long> ids);

    /** 轮换密钥（返回新密钥） */
    String rotateSecret(Long id);

    /**
     * 查询 Webhook 配置
     */
    SurveyWebhookConfigDto getWebhook();

    /**
     * 保存 Webhook 配置（首次保存自动生成签名密钥）
     */
    Long saveWebhook(SurveyWebhookConfigDto dto);

    /**
     * 发送 Webhook 测试事件
     */
    void testWebhook();

    /**
     * 分页查询 Webhook 投递日志
     */
    Page<SurveyWebhookLogDto> webhookLogPage(PageQuery pageQuery);

    /**
     * 分页查询事件规则
     */
    Page<SurveyEventRuleDto> eventRulePage(SurveyEventRuleDto query, PageQuery pageQuery);

    /**
     * 新建事件规则
     */
    Long saveEventRule(SurveyEventRuleDto dto);

    /**
     * 修改事件规则
     */
    void updateEventRule(SurveyEventRuleDto dto);

    /**
     * 删除事件规则
     */
    void removeEventRules(List<Long> ids);

    /**
     * 模拟触发事件规则（写入事件外发队列）
     */
    void simulateEventRule(Long id);

    /** 开放平台验签（成功返回应用信息，失败抛业务异常） */
    SurveyOpenAppDto verifyOpenRequest(String appKey, String timestamp, String nonce, String sign,
                                       String body, String path, String method, String clientIp);

    /** 投递 Outbox 待发送事件（写 Webhook 日志并置已发送） */
    int dispatchOutbox();

    /**
     * 查询集成概览统计
     */
    Map<String, Object> overview();

    /** 接收业务事件（写 Outbox 待投递） */
    void acceptEvent(String eventCode, String payload);
}
