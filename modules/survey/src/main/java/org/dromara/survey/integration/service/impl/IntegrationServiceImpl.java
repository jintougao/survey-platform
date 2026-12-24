package org.dromara.survey.integration.service.impl;

import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.survey.integration.domain.SurveyEventOutbox;
import org.dromara.survey.integration.domain.SurveyEventRule;
import org.dromara.survey.integration.domain.SurveyOpenApp;
import org.dromara.survey.integration.domain.SurveyOpenCallLog;
import org.dromara.survey.integration.domain.SurveyWebhookConfig;
import org.dromara.survey.integration.domain.SurveyWebhookLog;
import org.dromara.survey.integration.mapper.SurveyEventOutboxMapper;
import org.dromara.survey.integration.mapper.SurveyEventRuleMapper;
import org.dromara.survey.integration.mapper.SurveyOpenAppMapper;
import org.dromara.survey.integration.mapper.SurveyOpenCallLogMapper;
import org.dromara.survey.integration.mapper.SurveyWebhookConfigMapper;
import org.dromara.survey.integration.mapper.SurveyWebhookLogMapper;
import org.dromara.survey.integration.service.IIntegrationService;
import org.dromara.survey.integration.domain.dto.SurveyEventRuleDto;
import org.dromara.survey.integration.domain.dto.SurveyOpenAppDto;
import org.dromara.survey.integration.domain.dto.SurveyWebhookConfigDto;
import org.dromara.survey.integration.domain.dto.SurveyWebhookLogDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 集成与开放服务实现
 * <p>开放接口验签（canonical 签名 + 时间窗 + nonce 防重放 + IP 白名单 + 固定窗口限流，§5.5），
 * Webhook 由 Outbox 异步投递并按 1m/5m/30m/2h 退避重试（§3.11.6 / §7.4）。</p>
 */
@Service
@RequiredArgsConstructor
public class IntegrationServiceImpl implements IIntegrationService {

    private static final long TIMESTAMP_WINDOW_MS = 300_000L;
    private static final long NONCE_TTL_MS = 600_000L;

    private final SurveyOpenAppMapper appMapper;
    private final SurveyOpenCallLogMapper callLogMapper;
    private final SurveyWebhookConfigMapper webhookMapper;
    private final SurveyWebhookLogMapper webhookLogMapper;
    private final SurveyEventRuleMapper eventRuleMapper;
    private final SurveyEventOutboxMapper outboxMapper;
    /** 进程内固定窗口限流计数（key = appKey|path|minute） */
    private final Map<String, AtomicInteger> rateCounters = new ConcurrentHashMap<>();
    /** 进程内 nonce 防重放缓存（key = appKey:nonce，value = 首次请求时间戳） */
    private final Map<String, Long> nonceCache = new ConcurrentHashMap<>();

    @Value("${survey.webhook.max-retries:5}")
    private int webhookMaxRetries = 5;

    /**
     * 分页查询开放平台应用
     */
    @Override
    public Page<SurveyOpenAppDto> appPage(SurveyOpenAppDto query, PageQuery pageQuery) {
        Page<SurveyOpenApp> page = appMapper.selectPage(pageQuery.build(), buildQueryWrapper(query));
        Page<SurveyOpenAppDto> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        List<SurveyOpenAppDto> records = new ArrayList<>();
        for (SurveyOpenApp app : page.getRecords()) {
            records.add(toAppDto(app));
        }
        result.setRecords(records);
        return result;
    }

    /**
     * 构建开放平台应用查询条件
     */
    private LambdaQueryWrapper<SurveyOpenApp> buildQueryWrapper(SurveyOpenAppDto query) {
        LambdaQueryWrapper<SurveyOpenApp> lqw = Wrappers.lambdaQuery();
        if (query != null) {
            lqw.eq(query.getId() != null, SurveyOpenApp::getId, query.getId());
            lqw.like(StringUtils.isNotBlank(query.getAppName()), SurveyOpenApp::getAppName, query.getAppName());
            lqw.like(StringUtils.isNotBlank(query.getAppKey()), SurveyOpenApp::getAppKey, query.getAppKey());
            lqw.like(StringUtils.isNotBlank(query.getIpWhitelist()), SurveyOpenApp::getIpWhitelist, query.getIpWhitelist());
            lqw.eq(query.getRateLimitPerMin() != null, SurveyOpenApp::getRateLimitPerMin, query.getRateLimitPerMin());
            lqw.eq(query.getStatus() != null, SurveyOpenApp::getStatus, query.getStatus());
            lqw.eq(query.getExpireTime() != null, SurveyOpenApp::getExpireTime, query.getExpireTime());
            lqw.like(StringUtils.isNotBlank(query.getRemarks()), SurveyOpenApp::getRemarks, query.getRemarks());
        }
        lqw.orderByDesc(SurveyOpenApp::getId);
        return lqw;
    }

    /**
     * 新建开放平台应用（自动生成 appKey 与 appSecret）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveApp(SurveyOpenAppDto dto) {
        if (dto == null || StringUtils.isBlank(dto.getAppName())) {
            throw new ServiceException("应用名称不能为空");
        }
        SurveyOpenApp entity = MapstructUtils.convert(dto, SurveyOpenApp.class);
        Date now = new Date();
        Long userId = LoginHelper.getUserId();
        entity.setId(null);
        // 自动生成 appKey（ak+24 位随机串）与 appSecret（40 位随机串）
        entity.setAppKey("ak" + RandomUtil.randomString(24));
        entity.setAppSecret(RandomUtil.randomString(40));
        // 默认启用（status=0）、默认限流 100 次/分
        if (entity.getStatus() == null) {
            entity.setStatus(0);
        }
        if (entity.getRateLimitPerMin() == null) {
            entity.setRateLimitPerMin(100);
        }
        entity.setCreator(userId);
        entity.setUpdater(userId);
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        appMapper.insert(entity);
        return entity.getId();
    }

    /**
     * 修改开放平台应用（忽略前端回传的密钥）
     */
    @Override
    public void updateApp(SurveyOpenAppDto dto) {
        SurveyOpenApp exist = appMapper.selectById(dto == null ? null : dto.getId());
        if (exist == null) {
            throw new ServiceException("应用不存在");
        }
        SurveyOpenApp entity = MapstructUtils.convert(dto, SurveyOpenApp.class);
        // 保留原有 appKey 与 appSecret，仅更新其余配置字段
        entity.setAppKey(exist.getAppKey());
        // 密钥仅通过轮换接口变更，编辑应用时忽略前端回传（可能是脱敏后的 **** 串）
        entity.setAppSecret(exist.getAppSecret());
        entity.setUpdater(LoginHelper.getUserId());
        entity.setUpdateTime(new Date());
        appMapper.updateById(entity);
    }

    /**
     * 删除开放平台应用
     */
    @Override
    public void removeApps(List<Long> ids) {
        if (ids != null && !ids.isEmpty()) {
            appMapper.deleteByIds(ids);
        }
    }

    /** 轮换密钥（返回新密钥） */
    @Override
    public String rotateSecret(Long id) {
        SurveyOpenApp app = appMapper.selectById(id);
        if (app == null) {
            throw new ServiceException("应用不存在");
        }
        app.setAppSecret(RandomUtil.randomString(40));
        app.setUpdater(LoginHelper.getUserId());
        app.setUpdateTime(new Date());
        appMapper.updateById(app);
        return app.getAppSecret();
    }

    /**
     * 查询 Webhook 配置
     */
    @Override
    public SurveyWebhookConfigDto getWebhook() {
        // 单配置表：取最新一条配置记录
        SurveyWebhookConfig config = webhookMapper.selectOne(Wrappers.<SurveyWebhookConfig>lambdaQuery()
            .orderByDesc(SurveyWebhookConfig::getId).last("limit 1"));
        return config == null ? null : MapstructUtils.convert(config, SurveyWebhookConfigDto.class);
    }

    /**
     * 保存 Webhook 配置（首次自动生成签名密钥）
     */
    @Override
    public Long saveWebhook(SurveyWebhookConfigDto dto) {
        if (dto == null) {
            throw new ServiceException("参数不能为空");
        }
        // 单配置表：存在则更新，不存在则新建
        SurveyWebhookConfig exist = webhookMapper.selectOne(Wrappers.<SurveyWebhookConfig>lambdaQuery()
            .orderByDesc(SurveyWebhookConfig::getId).last("limit 1"));
        Date now = new Date();
        SurveyWebhookConfig entity = exist == null ? new SurveyWebhookConfig() : exist;
        entity.setCallbackUrl(dto.getCallbackUrl());
        // 未传入签名密钥时自动生成 32 位随机串
        entity.setSignSecret(StringUtils.isNotBlank(dto.getSignSecret()) ? dto.getSignSecret() : RandomUtil.randomString(32));
        entity.setEvents(dto.getEvents());
        entity.setEnabled(dto.getEnabled() == null ? 1 : dto.getEnabled());
        entity.setUpdater(LoginHelper.getUserId());
        entity.setUpdateTime(now);
        if (exist == null) {
            // 首次创建补齐创建人与创建时间
            entity.setCreator(LoginHelper.getUserId());
            entity.setCreateTime(now);
            webhookMapper.insert(entity);
        } else {
            webhookMapper.updateById(entity);
        }
        return entity.getId();
    }

    /**
     * 发送 Webhook 测试事件
     */
    @Override
    public void testWebhook() {
        SurveyWebhookConfig config = webhookMapper.selectOne(Wrappers.<SurveyWebhookConfig>lambdaQuery()
            .orderByDesc(SurveyWebhookConfig::getId).last("limit 1"));
        if (config == null || StringUtils.isBlank(config.getCallbackUrl())) {
            throw new ServiceException("请先配置 Webhook 回调地址");
        }
        // 立即同步投递一条 webhook.test 测试事件（不进入 Outbox）
        deliverWebhook(config, "webhook.test", "{\"message\":\"webhook test\"}", 0, null);
    }

    /**
     * 分页查询 Webhook 投递日志
     */
    @Override
    public Page<SurveyWebhookLogDto> webhookLogPage(PageQuery pageQuery) {
        return webhookLogMapper.selectVoPage(pageQuery.build(),
            Wrappers.<SurveyWebhookLog>lambdaQuery().orderByDesc(SurveyWebhookLog::getId));
    }

    /**
     * 分页查询事件规则
     */
    @Override
    public Page<SurveyEventRuleDto> eventRulePage(SurveyEventRuleDto query, PageQuery pageQuery) {
        return eventRuleMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(query));
    }

    /**
     * 构建事件规则查询条件
     */
    private LambdaQueryWrapper<SurveyEventRule> buildQueryWrapper(SurveyEventRuleDto query) {
        LambdaQueryWrapper<SurveyEventRule> lqw = Wrappers.lambdaQuery();
        if (query != null) {
            lqw.eq(query.getId() != null, SurveyEventRule::getId, query.getId());
            lqw.like(StringUtils.isNotBlank(query.getRuleName()), SurveyEventRule::getRuleName, query.getRuleName());
            lqw.eq(StringUtils.isNotBlank(query.getEventCode()), SurveyEventRule::getEventCode, query.getEventCode());
            lqw.eq(StringUtils.isNotBlank(query.getSourceSystem()), SurveyEventRule::getSourceSystem, query.getSourceSystem());
            lqw.eq(query.getActionType() != null, SurveyEventRule::getActionType, query.getActionType());
            lqw.eq(query.getTargetId() != null, SurveyEventRule::getTargetId, query.getTargetId());
            lqw.like(StringUtils.isNotBlank(query.getConditionJson()), SurveyEventRule::getConditionJson, query.getConditionJson());
            lqw.eq(query.getEnabled() != null, SurveyEventRule::getEnabled, query.getEnabled());
        }
        lqw.orderByDesc(SurveyEventRule::getId);
        return lqw;
    }

    /**
     * 新建事件规则
     */
    @Override
    public Long saveEventRule(SurveyEventRuleDto dto) {
        if (dto == null || StringUtils.isBlank(dto.getEventCode())) {
            throw new ServiceException("事件编码不能为空");
        }
        SurveyEventRule entity = MapstructUtils.convert(dto, SurveyEventRule.class);
        Date now = new Date();
        Long userId = LoginHelper.getUserId();
        entity.setId(null);
        entity.setEnabled(dto.getEnabled() == null ? 1 : dto.getEnabled());
        entity.setCreator(userId);
        entity.setUpdater(userId);
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        eventRuleMapper.insert(entity);
        return entity.getId();
    }

    /**
     * 修改事件规则
     */
    @Override
    public void updateEventRule(SurveyEventRuleDto dto) {
        if (dto == null || dto.getId() == null) {
            throw new ServiceException("规则ID不能为空");
        }
        SurveyEventRule entity = MapstructUtils.convert(dto, SurveyEventRule.class);
        entity.setUpdater(LoginHelper.getUserId());
        entity.setUpdateTime(new Date());
        eventRuleMapper.updateById(entity);
    }

    /**
     * 删除事件规则
     */
    @Override
    public void removeEventRules(List<Long> ids) {
        if (ids != null && !ids.isEmpty()) {
            eventRuleMapper.deleteByIds(ids);
        }
    }

    /**
     * 模拟触发事件规则（写入事件外发队列）
     */
    @Override
    public void simulateEventRule(Long id) {
        SurveyEventRule rule = eventRuleMapper.selectById(id);
        if (rule == null) {
            throw new ServiceException("事件规则不存在");
        }
        // 写入待发送事件队列（status=0），由 dispatchOutbox 异步投递
        SurveyEventOutbox outbox = new SurveyEventOutbox();
        outbox.setEventType(rule.getEventCode());
        outbox.setAggregateId(rule.getTargetId() == null ? "simulate" : String.valueOf(rule.getTargetId()));
        outbox.setPayload("{\"simulate\":true,\"ruleId\":" + id + "}");
        outbox.setStatus(0);
        outbox.setRetryCount(0);
        outbox.setNextRetryTime(new Date());
        outbox.setCreateTime(new Date());
        outboxMapper.insert(outbox);
    }

    /** 开放平台验签（成功返回应用信息，失败抛业务异常） */
    @Override
    public SurveyOpenAppDto verifyOpenRequest(String appKey, String timestamp, String nonce, String sign,
                                              String body, String path, String method, String clientIp) {
        long start = System.currentTimeMillis();
        int status = 200;
        try {
            // 缺少任一鉴权参数直接拒绝
            if (StringUtils.isBlank(appKey) || StringUtils.isBlank(timestamp) || StringUtils.isBlank(nonce)
                || StringUtils.isBlank(sign)) {
                throw new ServiceException("缺少鉴权参数", 40001);
            }
            // 查询应用并校验启用状态与有效期
            SurveyOpenApp app = appMapper.selectOne(Wrappers.<SurveyOpenApp>lambdaQuery()
                .eq(SurveyOpenApp::getAppKey, appKey).last("limit 1"));
            if (app == null || Integer.valueOf(1).equals(app.getStatus())) {
                throw new ServiceException("应用不存在或已停用", 40101);
            }
            if (app.getExpireTime() != null && new Date().after(app.getExpireTime())) {
                throw new ServiceException("应用已过期", 40101);
            }
            // IP 白名单校验
            if (!ipAllowed(app.getIpWhitelist(), clientIp)) {
                throw new ServiceException("IP 不在白名单", 40301);
            }
            // 时间戳必须是数字，后续再校验 ±300s 时间窗
            long ts;
            try {
                ts = Long.parseLong(timestamp);
            } catch (NumberFormatException e) {
                throw new ServiceException("时间戳非法", 40103);
            }
            // 时间戳支持秒级（设计口径）与毫秒级兜底：按位数判断
            long tsMillis = timestamp.length() <= 10 ? ts * 1000L : ts;
            if (Math.abs(System.currentTimeMillis() - tsMillis) > TIMESTAMP_WINDOW_MS) {
                throw new ServiceException("请求时间戳超出允许窗口", 40103);
            }
            // canonical = method \n path \n timestamp \n nonce \n sha256_hex(body)（§5.5）
            String canonical = (method == null ? "" : method.toUpperCase()) + "\n"
                + (path == null ? "" : path) + "\n" + timestamp + "\n" + nonce + "\n"
                + sha256Hex(body == null ? "" : body);
            String expected = hmacSha256(app.getAppSecret(), canonical);
            if (!expected.equalsIgnoreCase(sign)) {
                throw new ServiceException("签名校验失败", 40102);
            }
            // nonce 防重放：进程内缓存 TTL 600s，重复 nonce 拒绝
            long nowMs = System.currentTimeMillis();
            // 惰性清理过期 nonce 后原子写入当前 nonce，已存在则判定为重放
            nonceCache.entrySet().removeIf(e -> nowMs - e.getValue() > NONCE_TTL_MS);
            if (nonceCache.putIfAbsent(appKey + ":" + nonce, nowMs) != null) {
                throw new ServiceException("nonce 重复", 40104);
            }
            // 固定窗口限流：每 App / 每接口，按分钟窗口计数
            long minute = nowMs / 60_000L;
            String bucketKey = appKey + "|" + (path == null ? "" : path) + "|" + minute;
            int limit = resolveRateLimit(app, path);
            AtomicInteger counter = rateCounters.computeIfAbsent(bucketKey, k -> new AtomicInteger());
            // 当前分钟窗口计数超过限额则拒绝（42901）
            if (counter.incrementAndGet() > limit) {
                throw new ServiceException("触发限流（限额 " + limit + " 次/分）", 42901);
            }
            // 仅清理过期分钟窗口，避免误清其他 App 当前窗口计数
            rateCounters.keySet().removeIf(k -> !k.endsWith("|" + minute));
            return toAppDto(app);
        } catch (ServiceException e) {
            // 业务异常取错误码作为响应状态，异常继续向上抛出
            status = e.getCode() == null ? 500 : e.getCode();
            throw e;
        } finally {
            // 无论验签成功与否都写入调用日志，供审计查询；日志失败不影响主流程
            SurveyOpenCallLog log = new SurveyOpenCallLog();
            log.setAppKey(appKey);
            log.setApiPath(path);
            log.setMethod(method);
            log.setRequestTime(new Date());
            log.setResponseStatus(status);
            log.setCostMs((int) (System.currentTimeMillis() - start));
            log.setClientIp(clientIp);
            log.setReqSummary(body == null ? null : (body.length() > 200 ? body.substring(0, 200) : body));
            try {
                callLogMapper.insert(log);
            } catch (Exception ignored) {
                // 审计日志失败不影响主流程
            }
        }
    }

    /** 投递 Outbox 待发送事件（写 Webhook 日志并置已发送） */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int dispatchOutbox() {
        Date queryTime = new Date();
        // 仅取已到期的待发送 Outbox（next_retry_time 为空或 <= 当前时间）
        List<SurveyEventOutbox> pending = outboxMapper.selectList(Wrappers.<SurveyEventOutbox>lambdaQuery()
            .eq(SurveyEventOutbox::getStatus, 0)
            .and(w -> w.isNull(SurveyEventOutbox::getNextRetryTime)
                .or().le(SurveyEventOutbox::getNextRetryTime, queryTime))
            .orderByAsc(SurveyEventOutbox::getId)
            .last("limit 100"));
        if (pending.isEmpty()) {
            return 0;
        }
        // 取最新启用的 Webhook 配置
        SurveyWebhookConfig config = webhookMapper.selectOne(Wrappers.<SurveyWebhookConfig>lambdaQuery()
            .eq(SurveyWebhookConfig::getEnabled, 1).orderByDesc(SurveyWebhookConfig::getId).last("limit 1"));
        int sent = 0;
        // 逐条投递：成功置已发送，失败累加重试次数并按退避策略重排重试时间
        for (SurveyEventOutbox outbox : pending) {
            Date now = new Date();
            // 未配置/未启用 Webhook：事件直接消费为已发送，避免待发送队列无限积压
            if (config == null || StringUtils.isBlank(config.getCallbackUrl())
                || !subscribed(config.getEvents(), outbox.getEventType())) {
                outbox.setStatus(1);
                outbox.setSentTime(now);
                outboxMapper.updateById(outbox);
                sent++;
                continue;
            }
            int retryCount = outbox.getRetryCount() == null ? 0 : outbox.getRetryCount();
            int code = deliverWebhook(config, outbox.getEventType(), outbox.getPayload(), retryCount, outbox.getId());
            // 2xx 视为投递成功并清空下次重试时间
            if (code >= 200 && code < 300) {
                outbox.setStatus(1);
                outbox.setSentTime(now);
                outbox.setNextRetryTime(null);
                sent++;
            } else {
                // 非 2xx 或异常：累加重试次数，达上限标记失败，否则按退避策略延后重试
                retryCount++;
                outbox.setRetryCount(retryCount);
                outbox.setSentTime(null);
                if (retryCount >= webhookMaxRetries) {
                    // 重试耗尽标记失败（status=2），等待人工补推
                    outbox.setStatus(2);
                } else {
                    outbox.setStatus(0);
                    // 退避：1m / 5m / 30m / 2h
                    outbox.setNextRetryTime(new Date(now.getTime() + backoffMillis(retryCount)));
                }
            }
            outboxMapper.updateById(outbox);
        }
        return sent;
    }

    /**
     * 查询集成概览统计
     */
    @Override
    public Map<String, Object> overview() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("openAppCount", appMapper.selectCount(null));
        result.put("webhookEnabled", webhookMapper.selectCount(Wrappers.<SurveyWebhookConfig>lambdaQuery()
            .eq(SurveyWebhookConfig::getEnabled, 1)));
        result.put("eventRuleCount", eventRuleMapper.selectCount(null));
        result.put("pendingOutbox", outboxMapper.selectCount(Wrappers.<SurveyEventOutbox>lambdaQuery()
            .eq(SurveyEventOutbox::getStatus, 0)));
        result.put("callLogCount", callLogMapper.selectCount(null));
        return result;
    }

    /** 接收业务事件（写 Outbox 待投递） */
    @Override
    public void acceptEvent(String eventCode, String payload) {
        // 写入待发送 Outbox（status=0），next_retry_time 置为当前以便立即投递
        SurveyEventOutbox outbox = new SurveyEventOutbox();
        outbox.setEventType(eventCode);
        outbox.setPayload(payload == null ? "{}" : payload);
        outbox.setStatus(0);
        outbox.setRetryCount(0);
        outbox.setNextRetryTime(new Date());
        outbox.setCreateTime(new Date());
        outboxMapper.insert(outbox);
    }

    /**
     * 推送单条 Webhook（写 survey_webhook_log 并返回 HTTP 响应码；异常/超时返回 -1）
     * <p>载荷采用统一信封 {@code {eventId, event, timestamp, data}}（§3.11.6 / §5.5 示例）；
     * 签名：X-Webhook-Signature = hex(HMAC-sha256(signSecret, timestamp + "." + rawBody))（§5.5）</p>
     */
    private int deliverWebhook(SurveyWebhookConfig config, String event, String payload, int retryCount, Long webhookId) {
        long start = System.currentTimeMillis();
        int code = -1;
        int result = 1;
        String error = null;
        try {
            // 构造统一信封并按 timestamp.rawBody 计算签名，生成幂等事件 ID
            long timestamp = System.currentTimeMillis() / 1000L;
            String eventId = webhookId != null ? String.valueOf(webhookId) : UUID.randomUUID().toString();
            String rawBody = buildWebhookEnvelope(eventId, event, timestamp, payload);
            String sign = hmacSha256(config.getSignSecret(), timestamp + "." + rawBody);
            // 连接超时 3s、请求超时 5s，同步等待响应
            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(config.getCallbackUrl()))
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .header("X-Webhook-Signature", sign)
                .header("X-Webhook-Timestamp", String.valueOf(timestamp))
                .header("X-Webhook-Event", event == null ? "" : event)
                // 幂等事件 ID，消费方可据此去重（§3.11.6）
                .header("X-Webhook-Id", eventId)
                .POST(HttpRequest.BodyPublishers.ofString(rawBody, StandardCharsets.UTF_8));
            HttpResponse<String> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            code = response.statusCode();
            // 2xx 记为成功（result=0），其余记为失败
            result = code >= 200 && code < 300 ? 0 : 1;
        } catch (Exception e) {
            // 网络异常/超时统一记为 code=-1、result=1
            error = e.getMessage() == null ? "推送失败" : e.getMessage();
            code = -1;
        }
        // 无论成功失败都写入投递日志
        SurveyWebhookLog log = new SurveyWebhookLog();
        log.setEvent(event);
        log.setCallbackUrl(config.getCallbackUrl());
        log.setResponseCode(code);
        log.setCostMs((int) (System.currentTimeMillis() - start));
        log.setResult(result);
        log.setRetryCount(retryCount);
        log.setCreateTime(new Date());
        webhookLogMapper.insert(log);
        return code;
    }

    /**
     * 构造 Webhook 统一信封：{@code {"eventId":"...","event":"...","timestamp":秒,"data":{...}}}
     */
    private String buildWebhookEnvelope(String eventId, String event, long timestamp, String payload) {
        ObjectMapper mapper = JsonUtils.getObjectMapper();
        ObjectNode envelope = mapper.createObjectNode();
        envelope.put("eventId", eventId);
        envelope.put("event", event == null ? "" : event);
        envelope.put("timestamp", timestamp);
        JsonNode dataNode;
        // data 优先解析为 JSON 节点，负载非法 JSON 时降级为文本节点
        try {
            dataNode = StringUtils.isBlank(payload) ? mapper.createObjectNode() : mapper.readTree(payload);
        } catch (Exception e) {
            dataNode = mapper.getNodeFactory().textNode(payload == null ? "" : payload);
        }
        envelope.set("data", dataNode);
        return envelope.toString();
    }

    /**
     * 应用实体转 DTO（密钥脱敏展示）
     */
    private SurveyOpenAppDto toAppDto(SurveyOpenApp app) {
        SurveyOpenAppDto dto = MapstructUtils.convert(app, SurveyOpenAppDto.class);
        // 密钥仅保留前 4 位与后 4 位，中间以 **** 脱敏展示
        if (dto != null && dto.getAppSecret() != null && dto.getAppSecret().length() > 8) {
            dto.setAppSecret(dto.getAppSecret().substring(0, 4) + "****" + dto.getAppSecret().substring(dto.getAppSecret().length() - 4));
        }
        return dto;
    }

    /**
     * 判断 Webhook 是否订阅了指定事件；events 为空视为订阅全部
     */
    private boolean subscribed(String events, String eventType) {
        if (StringUtils.isBlank(events)) {
            return true;
        }
        if (eventType == null) {
            return false;
        }
        // 逗号分隔，忽略大小写与首尾空白匹配事件编码
        for (String item : events.split(",")) {
            if (eventType.equalsIgnoreCase(item.trim())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 退避重试间隔：1m / 5m / 30m / 2h
     */
    private long backoffMillis(int retryCount) {
        // 第 1~3 次失败分别间隔 1m/5m/30m，其余统一 2h
        return switch (retryCount) {
            case 1 -> 60_000L;
            case 2 -> 300_000L;
            case 3 -> 1_800_000L;
            default -> 7_200_000L;
        };
    }

    /**
     * 接口限流：App 默认限流与接口默认限流取较小值（§3.16.2 接口清单）
     */
    private int resolveRateLimit(SurveyOpenApp app, String path) {
        int appLimit = app.getRateLimitPerMin() == null ? 100 : app.getRateLimitPerMin();
        if (path == null) {
            return appLimit;
        }
        // 按接口取更严格上限：答卷提交 50、工单创建 30、问卷列表 100 次/分
        if (path.startsWith("/open/survey/answer/")) {
            return Math.min(appLimit, 50);
        }
        if ("/open/ticket/create".equals(path)) {
            return Math.min(appLimit, 30);
        }
        if ("/open/survey/list".equals(path)) {
            return Math.min(appLimit, 100);
        }
        return appLimit;
    }

    /**
     * IP 白名单校验：支持逗号/分号/空白分隔的单个 IP 或 IPv4 CIDR；空白表示不限制
     */
    private boolean ipAllowed(String whitelist, String clientIp) {
        // 白名单为空表示不限制 IP
        if (StringUtils.isBlank(whitelist)) {
            return true;
        }
        if (StringUtils.isBlank(clientIp)) {
            return false;
        }
        String ip = clientIp.trim();
        // 去掉 IPv4-mapped IPv6 前缀（::ffff:）
        if (ip.startsWith("::ffff:")) {
            ip = ip.substring("::ffff:".length());
        }
        // 逐条匹配：含 "/" 按 CIDR 网段判定，否则按精确 IP 比较
        for (String rule : whitelist.split("[,;\\s]+")) {
            if (StringUtils.isBlank(rule)) {
                continue;
            }
            if (rule.contains("/")) {
                if (cidrMatches(rule.trim(), ip)) {
                    return true;
                }
            } else if (rule.trim().equals(ip)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 判断 IPv4 地址是否命中 CIDR 网段
     */
    private boolean cidrMatches(String cidr, String ip) {
        // 校验 CIDR 格式（a.b.c.d/prefix）与前缀范围 0–32
        String[] parts = cidr.split("/");
        if (parts.length != 2) {
            return false;
        }
        long ipNum = ipv4ToLong(ip);
        long netNum = ipv4ToLong(parts[0]);
        if (ipNum < 0 || netNum < 0) {
            return false;
        }
        int prefix;
        try {
            prefix = Integer.parseInt(parts[1].trim());
        } catch (NumberFormatException e) {
            return false;
        }
        if (prefix < 0 || prefix > 32) {
            return false;
        }
        // 计算前缀掩码后比较网络位是否一致
        long mask = prefix == 0 ? 0L : (0xFFFFFFFFL << (32 - prefix)) & 0xFFFFFFFFL;
        return (ipNum & mask) == (netNum & mask);
    }

    /**
     * IPv4 地址转长整型（非法地址返回 -1）
     */
    private long ipv4ToLong(String ip) {
        if (ip == null) {
            return -1L;
        }
        // 四段十进制，每段 0–255，非法地址返回 -1
        String[] parts = ip.trim().split("\\.");
        if (parts.length != 4) {
            return -1L;
        }
        long value = 0L;
        try {
            for (String part : parts) {
                int n = Integer.parseInt(part);
                if (n < 0 || n > 255) {
                    return -1L;
                }
                value = (value << 8) | n;
            }
            return value & 0xFFFFFFFFL;
        } catch (NumberFormatException e) {
            return -1L;
        }
    }

    /**
     * 计算字符串的 SHA-256 十六进制摘要
     */
    private String sha256Hex(String value) {
        try {
            // 摘要失败返回空串，后续签名比对自然失败
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    /**
     * 计算 HMAC-SHA256 十六进制签名
     */
    private String hmacSha256(String secret, String data) {
        try {
            // 签名计算失败返回空串，由调用方比对判定失败
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec((secret == null ? "" : secret).getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] bytes = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }
}
