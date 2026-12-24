package org.dromara.survey.collect.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.survey.collect.domain.SurveyDelivery;
import org.dromara.survey.collect.event.AnswerSubmittedEvent;
import org.dromara.survey.collect.mapper.SurveyDeliveryMapper;
import org.dromara.survey.integration.service.IIntegrationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.text.SimpleDateFormat;
import java.util.TimeZone;

/**
 * 答卷提交后事件处理器（《满意度问卷系统设计》§3.7.5 / §5.3）
 * <p>监听 {@link AnswerSubmittedEvent}（事务提交后触发）：
 * ① 写 Outbox 事件 {@code survey.submit}；
 * ② 投放任务样本达标时写 {@code sample.reached}。
 * 写 Outbox 失败只记录告警，不阻断主链路（由对账任务补偿）。</p>
 */
@Component
@RequiredArgsConstructor
public class AnswerSubmittedHandler {

    private static final Logger log = LoggerFactory.getLogger(AnswerSubmittedHandler.class);

    private final IIntegrationService integrationService;
    private final SurveyDeliveryMapper deliveryMapper;

    /**
     * 答卷提交后事件处理：转发开放平台事件并触发自动下发
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onAnswerSubmitted(AnswerSubmittedEvent event) {
        if (event == null || event.answerId() == null) {
            return;
        }
        try {
            // 组装 survey.submit 事件载荷：渠道缺省回退为 H5_LINK
            ObjectMapper mapper = JsonUtils.getObjectMapper();
            ObjectNode submitPayload = mapper.createObjectNode();
            submitPayload.put("surveyId", event.surveyId());
            submitPayload.put("versionId", event.versionId());
            submitPayload.put("answerId", event.answerId());
            submitPayload.put("submitTime", formatTime(event));
            submitPayload.put("channel", event.channelCode() == null ? "H5_LINK" : event.channelCode());
            integrationService.acceptEvent("survey.submit", submitPayload.toString());

            // 投放任务样本达标时追加 sample.reached 事件，回查任务获取最新回收量与目标样本量
            if (event.sampleReached() && event.deliveryId() != null) {
                SurveyDelivery delivery = deliveryMapper.selectById(event.deliveryId());
                if (delivery != null) {
                    ObjectNode reachedPayload = mapper.createObjectNode();
                    reachedPayload.put("deliveryId", delivery.getId());
                    reachedPayload.put("surveyId", event.surveyId());
                    reachedPayload.put("versionId", event.versionId());
                    reachedPayload.put("answerCount", delivery.getAnswerCount());
                    reachedPayload.put("sampleTarget", delivery.getSampleTarget());
                    integrationService.acceptEvent("sample.reached", reachedPayload.toString());
                }
            }
        } catch (Exception e) {
            // 失败仅记录告警不向上抛出：主事务已提交，由对账任务补偿 Outbox
            log.warn("答卷提交事件写入 Outbox 失败 answerId={}: {}", event.answerId(), e.getMessage());
        }
    }

    /**
     * 格式化事件提交时间为 yyyy-MM-dd HH:mm:ss
     */
    private String formatTime(AnswerSubmittedEvent event) {
        if (event.submitTime() == null) {
            return null;
        }
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        fmt.setTimeZone(TimeZone.getDefault());
        return fmt.format(event.submitTime());
    }
}
