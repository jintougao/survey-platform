package org.dromara.survey.collect.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.survey.collect.domain.SurveyDelivery;
import org.dromara.survey.collect.mapper.SurveyDeliveryMapper;
import org.dromara.survey.collect.service.ISurveyDeliveryService;
import org.dromara.survey.collect.domain.dto.SurveyDeliveryDto;
import org.dromara.survey.integration.service.IIntegrationService;
import org.dromara.survey.support.utils.JsonSupport;
import org.dromara.survey.survey.domain.SurveyVersion;
import org.dromara.survey.survey.domain.enums.VersionStatusEnum;
import org.dromara.survey.survey.event.SurveyPublishedEvent;
import org.dromara.survey.survey.mapper.SurveyVersionMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 问卷发布后自动下发处理器（《满意度问卷系统设计》§3.0.6.1）
 * <p>
 * 监听 {@link SurveyPublishedEvent}（事务提交后触发）：
 * ① 写入事件 Outbox 供集成域 Webhook 投递；
 * ② 版本 {@code auto_dispatch ∈ {1,2}} 且 {@code dispatch_default_json} 校验通过时，
 * 自动创建投放任务（1 立即 → 投放中；2 定时 → 待生效）并生成入口链接。
 * 自动下发失败不阻断版本生效，仅记录告警，回退为「待收集（未配置投放）」由管理员人工下发。
 * </p>
 */
@Component
@RequiredArgsConstructor
public class AutoDeliveryHandler {

    private static final Logger log = LoggerFactory.getLogger(AutoDeliveryHandler.class);
    /** 自动生成任务的名称前缀（用于幂等去重与日志识别） */
    private static final String AUTO_TASK_PREFIX = "系统自动下发-";

    private final SurveyVersionMapper versionMapper;
    private final SurveyDeliveryMapper deliveryMapper;
    private final ISurveyDeliveryService deliveryService;
    private final IIntegrationService integrationService;

    /**
     * 问卷发布后事件处理：写入事件外发记录，并按配置自动创建投放任务
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onSurveyPublished(SurveyPublishedEvent event) {
        if (event == null || event.versionId() == null) {
            return;
        }
        // 先写发布事件 Outbox（内部失败仅告警，不影响后续自动下发）
        writeOutbox(event);
        Integer autoDispatch = event.autoDispatch();
        // 未配置自动下发（auto_dispatch 为 0 或空）直接返回
        if (autoDispatch == null || autoDispatch == 0) {
            return;
        }
        try {
            autoCreateDelivery(event, autoDispatch);
        } catch (Exception e) {
            // 失败兜底：版本保持生效，不阻断审批；管理员可在投放页人工下发
            log.warn("问卷发布后自动下发失败，回退为待收集 versionId={}: {}", event.versionId(), e.getMessage());
        }
    }

    /**
     * 将问卷发布事件投递给开放平台事件接收
     */
    private void writeOutbox(SurveyPublishedEvent event) {
        try {
            // 组装发布事件载荷（occurredAt 以毫秒时间戳传递）
            ObjectMapper mapper = JsonUtils.getObjectMapper();
            ObjectNode payload = mapper.createObjectNode();
            payload.put("surveyId", event.surveyId());
            payload.put("versionId", event.versionId());
            payload.put("autoDispatch", event.autoDispatch());
            payload.put("dispatchDefaultHash", event.dispatchDefaultHash());
            if (event.occurredAt() != null) {
                payload.put("occurredAt", event.occurredAt().getTime());
            } else {
                payload.putNull("occurredAt");
            }
            integrationService.acceptEvent("SURVEY_PUBLISHED", payload.toString());
        } catch (Exception e) {
            // Outbox 写入失败仅告警，由对账任务补偿
            log.warn("发布事件写入 Outbox 失败 versionId={}: {}", event.versionId(), e.getMessage());
        }
    }

    /**
     * 按版本默认下发配置自动创建投放任务（同版本幂等）
     */
    private void autoCreateDelivery(SurveyPublishedEvent event, int autoDispatch) {
        SurveyVersion version = versionMapper.selectById(event.versionId());
        // 仅生效版本允许自动下发
        if (version == null || !VersionStatusEnum.ACTIVE.getCode().equals(version.getStatus())) {
            return;
        }
        // 幂等：同一版本已存在自动生成的未取消任务则不重复创建
        Long exists = deliveryMapper.selectCount(Wrappers.<SurveyDelivery>lambdaQuery()
            .eq(SurveyDelivery::getVersionId, version.getId())
            .likeRight(SurveyDelivery::getTaskName, AUTO_TASK_PREFIX)
            .ne(SurveyDelivery::getStatus, 9));
        if (exists != null && exists > 0) {
            return;
        }
        // 解析默认投放配置 JSON，非对象视为非法配置
        JsonNode config = JsonSupport.parse(version.getDispatchDefaultJson());
        if (config == null || !config.isObject()) {
            throw new ServiceException("默认投放配置为空或格式非法");
        }
        Integer targetType = intField(config, "targetType");
        String channelCodes = channelCodesOf(config);
        // 设计约束：至少具备投放对象与渠道/入口方式才可自动下发
        if (targetType == null || StringUtils.isBlank(channelCodes)) {
            throw new ServiceException("默认投放配置缺少投放对象或渠道");
        }
        // 组装投放任务：任务名统一使用 AUTO_TASK_PREFIX 前缀以便幂等去重
        Date now = new Date();
        SurveyDeliveryDto dto = new SurveyDeliveryDto();
        dto.setSurveyId(version.getSurveyId());
        dto.setVersionId(version.getId());
        dto.setTaskName(AUTO_TASK_PREFIX + (StringUtils.isNotBlank(version.getTitle())
            ? version.getTitle() : "问卷" + version.getSurveyId()));
        dto.setTargetType(targetType);
        // 目标范围兼容字符串与 JSON 对象两种写法
        JsonNode scopeNode = config.get("targetScope");
        if (scopeNode != null && !scopeNode.isNull()) {
            dto.setTargetScope(scopeNode.isTextual() ? scopeNode.asText() : scopeNode.toString());
        }
        dto.setChannelCodes(channelCodes);
        // 周期与循环配置直接透传
        dto.setPeriodType(intField(config, "periodType"));
        dto.setCycleType(intField(config, "cycleType"));
        // 起止时间缺省时回落到版本投放窗口
        dto.setStartTime(dateField(config, "startTime", version.getStartTime()));
        dto.setEndTime(dateField(config, "endTime", version.getEndTime()));
        dto.setSampleTarget(intField(config, "sampleTarget"));
        dto.setSampleMax(intField(config, "sampleMax"));
        dto.setSampleMin(intField(config, "sampleMin"));
        dto.setAnonymousOverride(intField(config, "anonymousOverride"));
        dto.setTriggerType(intField(config, "triggerType"));
        dto.setTriggerTime(dateField(config, "triggerTime", null));
        dto.setBizType(1);
        Long deliveryId = deliveryService.create(dto);
        // 自动下发状态：1 立即 → 投放中(2)；2 定时/条件 → 待生效(1)
        SurveyDelivery delivery = deliveryMapper.selectById(deliveryId);
        if (delivery != null) {
            if (autoDispatch == 2) {
                delivery.setStatus(1);
                if (delivery.getTriggerTime() == null) {
                    delivery.setTriggerTime(delivery.getStartTime() != null ? delivery.getStartTime() : now);
                }
            } else {
                delivery.setStatus(2);
            }
            delivery.setUpdateTime(now);
            deliveryMapper.updateById(delivery);
        }
        // 生成入口链接（H5/二维码/嵌入共用）
        deliveryService.createLink(deliveryId, null);
    }

    /**
     * 读取 JSON 整数字段（兼容数字与数字字符串）
     */
    private Integer intField(JsonNode node, String field) {
        JsonNode v = node.get(field);
        if (v == null || v.isNull()) {
            return null;
        }
        // 兼容数字与纯数字字符串两种配置写法
        if (v.isNumber()) {
            return v.asInt();
        }
        if (v.isTextual() && v.asText().matches("-?\\d+")) {
            return Integer.valueOf(v.asText());
        }
        return null;
    }

    /**
     * 读取 JSON 配置中的渠道编码并拼接为逗号分隔字符串
     */
    private String channelCodesOf(JsonNode config) {
        JsonNode v = config.get("channelCodes");
        if (v == null || v.isNull()) {
            return null;
        }
        if (v.isArray()) {
            // 数组形式：去空去空白后以逗号拼接
            List<String> list = new ArrayList<>();
            v.forEach(n -> {
                if (n != null && !n.isNull() && StringUtils.isNotBlank(n.asText())) {
                    list.add(n.asText().trim());
                }
            });
            return String.join(",", list);
        }
        return v.asText(null);
    }

    /**
     * 读取 JSON 日期字段（支持时间戳与多种日期格式），缺失时回退默认值
     */
    private Date dateField(JsonNode node, String field, Date fallback) {
        JsonNode v = node.get(field);
        if (v == null || v.isNull()) {
            return fallback;
        }
        if (v.isNumber()) {
            return new Date(v.asLong());
        }
        String text = v.asText(null);
        if (StringUtils.isBlank(text)) {
            return fallback;
        }
        // 截取到秒级后依次尝试常见日期格式，均失败时回退默认值
        String candidate = text.length() > 19 ? text.substring(0, 19) : text;
        for (String pattern : new String[]{"yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd'T'HH:mm:ss", "yyyy-MM-dd"}) {
            try {
                SimpleDateFormat fmt = new SimpleDateFormat(pattern);
                fmt.setLenient(false);
                return fmt.parse(candidate);
            } catch (Exception ignored) {
                // 尝试下一种格式
            }
        }
        return fallback;
    }
}
