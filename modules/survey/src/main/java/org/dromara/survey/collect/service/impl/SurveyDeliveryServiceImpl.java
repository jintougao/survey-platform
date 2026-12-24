package org.dromara.survey.collect.service.impl;

import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.survey.collect.domain.SurveyChannelBind;
import org.dromara.survey.collect.domain.SurveyDelivery;
import org.dromara.survey.collect.domain.SurveyDeliveryLog;
import org.dromara.survey.collect.domain.SurveyLink;
import org.dromara.survey.collect.mapper.SurveyChannelBindMapper;
import org.dromara.survey.collect.mapper.SurveyDeliveryLogMapper;
import org.dromara.survey.collect.mapper.SurveyDeliveryMapper;
import org.dromara.survey.collect.mapper.SurveyLinkMapper;
import org.dromara.survey.collect.service.ISurveyDeliveryService;
import org.dromara.survey.collect.domain.dto.DeliveryLogQueryDto;
import org.dromara.survey.collect.domain.dto.DeliveryTriggerDto;
import org.dromara.survey.collect.domain.dto.LinkCreateDto;
import org.dromara.survey.collect.domain.dto.LinkResultDto;
import org.dromara.survey.collect.domain.dto.SurveyChannelBindDto;
import org.dromara.survey.collect.domain.dto.SurveyDeliveryDto;
import org.dromara.survey.collect.domain.dto.SurveyDeliveryLogDto;
import org.dromara.survey.survey.domain.SurveyInfo;
import org.dromara.survey.survey.domain.SurveyVersion;
import org.dromara.survey.survey.domain.enums.VersionStatusEnum;
import org.dromara.survey.survey.mapper.SurveyInfoMapper;
import org.dromara.survey.survey.mapper.SurveyVersionMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 投放任务服务实现
 * <p>状态机：0 草稿 → 1 待生效 → 2 投放中 → 3 已停止 / 4 已达标 / 5 已结束 / 9 已取消</p>
 */
@Service
@RequiredArgsConstructor
public class SurveyDeliveryServiceImpl implements ISurveyDeliveryService {

    private final SurveyDeliveryMapper deliveryMapper;
    private final SurveyDeliveryLogMapper logMapper;
    private final SurveyChannelBindMapper channelBindMapper;
    private final SurveyLinkMapper linkMapper;
    private final SurveyInfoMapper surveyInfoMapper;
    private final SurveyVersionMapper versionMapper;

    @Value("${survey.delivery.base-url:https://survey.example}")
    private String baseUrl = "https://survey.example";
    @Value("${survey.link.sign-secret:survey-link-secret}")
    private String signSecret = "survey-link-secret";

    /**
     * 分页查询投放任务列表（排除已删除）
     */
    @Override
    public Page<SurveyDeliveryDto> page(SurveyDeliveryDto query, PageQuery pageQuery) {
        return deliveryMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(query));
    }

    /**
     * 构建投放任务查询条件
     */
    private LambdaQueryWrapper<SurveyDelivery> buildQueryWrapper(SurveyDeliveryDto query) {
        LambdaQueryWrapper<SurveyDelivery> lqw = Wrappers.lambdaQuery();
        // 排除已取消（逻辑删除）任务
        lqw.ne(SurveyDelivery::getStatus, 9);
        if (query != null) {
            lqw.eq(query.getId() != null, SurveyDelivery::getId, query.getId());
            lqw.eq(query.getSurveyId() != null, SurveyDelivery::getSurveyId, query.getSurveyId());
            lqw.eq(query.getVersionId() != null, SurveyDelivery::getVersionId, query.getVersionId());
            lqw.like(StringUtils.isNotBlank(query.getTaskName()), SurveyDelivery::getTaskName, query.getTaskName());
            lqw.eq(query.getTargetType() != null, SurveyDelivery::getTargetType, query.getTargetType());
            lqw.like(StringUtils.isNotBlank(query.getTargetScope()), SurveyDelivery::getTargetScope, query.getTargetScope());
            lqw.like(StringUtils.isNotBlank(query.getChannelCodes()), SurveyDelivery::getChannelCodes, query.getChannelCodes());
            lqw.eq(query.getPeriodType() != null, SurveyDelivery::getPeriodType, query.getPeriodType());
            lqw.eq(query.getCycleType() != null, SurveyDelivery::getCycleType, query.getCycleType());
            lqw.eq(query.getStartTime() != null, SurveyDelivery::getStartTime, query.getStartTime());
            lqw.eq(query.getEndTime() != null, SurveyDelivery::getEndTime, query.getEndTime());
            lqw.eq(query.getSampleTarget() != null, SurveyDelivery::getSampleTarget, query.getSampleTarget());
            lqw.eq(query.getSampleMax() != null, SurveyDelivery::getSampleMax, query.getSampleMax());
            lqw.eq(query.getSampleMin() != null, SurveyDelivery::getSampleMin, query.getSampleMin());
            lqw.eq(query.getAnonymousOverride() != null, SurveyDelivery::getAnonymousOverride, query.getAnonymousOverride());
            lqw.eq(query.getTriggerType() != null, SurveyDelivery::getTriggerType, query.getTriggerType());
            lqw.eq(query.getTriggerTime() != null, SurveyDelivery::getTriggerTime, query.getTriggerTime());
            lqw.like(StringUtils.isNotBlank(query.getTriggerCondition()), SurveyDelivery::getTriggerCondition, query.getTriggerCondition());
            lqw.eq(query.getRuleId() != null, SurveyDelivery::getRuleId, query.getRuleId());
            lqw.eq(query.getBizType() != null, SurveyDelivery::getBizType, query.getBizType());
            lqw.eq(query.getSourceTicketId() != null, SurveyDelivery::getSourceTicketId, query.getSourceTicketId());
            lqw.eq(query.getStatus() != null, SurveyDelivery::getStatus, query.getStatus());
            lqw.eq(query.getAnswerCount() != null, SurveyDelivery::getAnswerCount, query.getAnswerCount());
            lqw.eq(query.getValidAnswerCount() != null, SurveyDelivery::getValidAnswerCount, query.getValidAnswerCount());
            lqw.eq(query.getReachCount() != null, SurveyDelivery::getReachCount, query.getReachCount());
        }
        lqw.orderByDesc(SurveyDelivery::getId);
        return lqw;
    }

    /**
     * 查询投放任务详情
     */
    @Override
    public SurveyDeliveryDto detail(Long id) {
        return MapstructUtils.convert(requireDelivery(id), SurveyDeliveryDto.class);
    }

    /**
     * 新建投放任务（校验问卷与生效版本、配置合法性）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(SurveyDeliveryDto dto) {
        // 校验必填参数：问卷与版本
        if (dto == null || dto.getSurveyId() == null || dto.getVersionId() == null) {
            throw new ServiceException("问卷与版本不能为空");
        }
        SurveyInfo survey = surveyInfoMapper.selectById(dto.getSurveyId());
        if (survey == null) {
            throw new ServiceException("问卷不存在");
        }
        SurveyVersion version = versionMapper.selectById(dto.getVersionId());
        // 投放任务只能锁定生效版本
        if (version == null || !VersionStatusEnum.ACTIVE.getCode().equals(version.getStatus())) {
            throw new ServiceException("投放任务只能锁定生效版本");
        }
        SurveyDelivery entity = MapstructUtils.convert(dto, SurveyDelivery.class);
        Date now = new Date();
        Long userId = LoginHelper.getUserId();
        entity.setId(null);
        // 填充缺省配置：匿名覆盖、对象类型、周期类型、触发类型、业务类型、任务名称
        if (entity.getAnonymousOverride() == null) {
            entity.setAnonymousOverride(0);
        }
        if (entity.getTargetType() == null) {
            entity.setTargetType(1);
        }
        if (entity.getPeriodType() == null) {
            entity.setPeriodType(1);
        }
        if (entity.getTriggerType() == null) {
            entity.setTriggerType(1);
        }
        if (entity.getBizType() == null) {
            entity.setBizType(1);
        }
        if (entity.getTaskName() == null) {
            entity.setTaskName(survey.getTitle());
        }
        // 未指定起止时间时回落到版本投放窗口
        if (entity.getStartTime() == null && entity.getEndTime() == null) {
            entity.setStartTime(version.getStartTime());
            entity.setEndTime(version.getEndTime());
        }
        int status = 0;
        // 触发类型 2（定时）且触发时间在将来 → 待生效(1)，否则直接投放中(2)；其余触发类型保持草稿(0)
        if (Integer.valueOf(2).equals(entity.getTriggerType())) {
            status = entity.getTriggerTime() != null && entity.getTriggerTime().after(now) ? 1 : 2;
        }
        entity.setStatus(status);
        // 回收与触达计数初始化
        entity.setAnswerCount(0);
        entity.setValidAnswerCount(0);
        entity.setReachCount(0);
        entity.setCreator(userId);
        entity.setUpdater(userId);
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        deliveryMapper.insert(entity);
        return entity.getId();
    }

    /**
     * 修改投放任务
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(SurveyDeliveryDto dto) {
        SurveyDelivery exist = requireDelivery(dto.getId());
        // 仅草稿(0)/待生效(1)/已停止(3) 状态允许修改
        if (!Integer.valueOf(0).equals(exist.getStatus()) && !Integer.valueOf(1).equals(exist.getStatus())
            && !Integer.valueOf(3).equals(exist.getStatus())) {
            throw new ServiceException("仅草稿/待生效/已停止任务可修改");
        }
        SurveyDelivery entity = MapstructUtils.convert(dto, SurveyDelivery.class);
        // 状态与回收计数不随编辑变更，防止覆盖运行期数据
        entity.setStatus(exist.getStatus());
        entity.setAnswerCount(exist.getAnswerCount());
        entity.setValidAnswerCount(exist.getValidAnswerCount());
        entity.setReachCount(exist.getReachCount());
        entity.setUpdater(LoginHelper.getUserId());
        entity.setUpdateTime(new Date());
        deliveryMapper.updateById(entity);
    }

    /**
     * 逻辑删除投放任务
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void remove(List<Long> ids) {
        if (ids == null) {
            return;
        }
        for (Long id : ids) {
            SurveyDelivery delivery = requireDelivery(id);
            // 仅草稿或已取消任务可操作
            if (!Integer.valueOf(0).equals(delivery.getStatus()) && !Integer.valueOf(9).equals(delivery.getStatus())) {
                throw new ServiceException("仅草稿任务可取消");
            }
            // 逻辑删除：置为已取消(9)
            delivery.setStatus(9);
            delivery.setUpdater(LoginHelper.getUserId());
            delivery.setUpdateTime(new Date());
            deliveryMapper.updateById(delivery);
        }
    }

    /** 立即投放 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void start(Long id) {
        SurveyDelivery delivery = requireDelivery(id);
        // 仅草稿、待生效、已停止状态可投放
        if (!Integer.valueOf(0).equals(delivery.getStatus()) && !Integer.valueOf(1).equals(delivery.getStatus())
            && !Integer.valueOf(3).equals(delivery.getStatus())) {
            throw new ServiceException("当前状态不可投放");
        }
        SurveyVersion version = versionMapper.selectById(delivery.getVersionId());
        // 锁定版本必须仍为生效版本，否则需调整投放任务
        if (version == null || !VersionStatusEnum.ACTIVE.getCode().equals(version.getStatus())) {
            throw new ServiceException("锁定版本不是生效版本，请调整投放任务");
        }
        Date now = new Date();
        // 已过结束时间不可投放
        if (delivery.getEndTime() != null && now.after(delivery.getEndTime())) {
            throw new ServiceException("投放窗口已结束");
        }
        // 开始时间未到 → 待生效(1)，否则立即投放中(2)
        if (delivery.getStartTime() != null && now.before(delivery.getStartTime())) {
            delivery.setStatus(1);
        } else {
            delivery.setStatus(2);
        }
        delivery.setUpdater(LoginHelper.getUserId());
        delivery.setUpdateTime(now);
        deliveryMapper.updateById(delivery);
    }

    /** 停止投放 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void stop(Long id) {
        SurveyDelivery delivery = requireDelivery(id);
        // 仅待生效或投放中任务可停止
        if (!Integer.valueOf(2).equals(delivery.getStatus()) && !Integer.valueOf(1).equals(delivery.getStatus())) {
            throw new ServiceException("当前状态不可停止");
        }
        // 置为已停止(3)
        delivery.setStatus(3);
        delivery.setUpdater(LoginHelper.getUserId());
        delivery.setUpdateTime(new Date());
        deliveryMapper.updateById(delivery);
    }

    /** 恢复投放（窗口内） */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resume(Long id) {
        SurveyDelivery delivery = requireDelivery(id);
        // 仅已停止任务可恢复
        if (!Integer.valueOf(3).equals(delivery.getStatus())) {
            throw new ServiceException("仅已停止的任务可恢复");
        }
        Date now = new Date();
        // 投放窗口已结束不可恢复
        if (delivery.getEndTime() != null && now.after(delivery.getEndTime())) {
            throw new ServiceException("投放窗口已结束，无法恢复");
        }
        // 恢复为投放中(2)
        delivery.setStatus(2);
        delivery.setUpdater(LoginHelper.getUserId());
        delivery.setUpdateTime(now);
        deliveryMapper.updateById(delivery);
    }

    /** 手动下发（记录触达日志） */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void trigger(Long id, DeliveryTriggerDto dto) {
        SurveyDelivery delivery = requireDelivery(id);
        // 仅草稿或投放中任务可下发；草稿任务下发时自动晋升为投放中(2)
        if (Integer.valueOf(2).equals(delivery.getStatus()) || Integer.valueOf(0).equals(delivery.getStatus())) {
            if (Integer.valueOf(0).equals(delivery.getStatus())) {
                delivery.setStatus(2);
                delivery.setUpdateTime(new Date());
                deliveryMapper.updateById(delivery);
            }
        } else {
            throw new ServiceException("仅草稿或投放中的任务可下发");
        }
        // 未指定渠道时回退任务配置的渠道列表
        List<String> channels = dto == null || dto.getChannelCodes() == null || dto.getChannelCodes().isEmpty()
            ? splitChannels(delivery.getChannelCodes()) : dto.getChannelCodes();
        Date now = new Date();
        int target = dto == null || dto.getTargetCount() == null ? 0 : dto.getTargetCount();
        // 逐渠道写入触达日志，批次号由 TR + 时间戳 + 3 位随机数组成
        for (String channel : channels) {
            SurveyDeliveryLog log = new SurveyDeliveryLog();
            log.setDeliveryId(delivery.getId());
            log.setBatchNo("TR" + System.currentTimeMillis() + RandomUtil.randomNumbers(3));
            log.setChannelCode(channel);
            log.setAction("TRIGGER");
            log.setTargetCount(target);
            log.setSuccessCount(target);
            log.setFailCount(0);
            log.setStatus(1);
            log.setContentSummary(dto == null ? null : dto.getContentSummary());
            log.setOperatorId(LoginHelper.getUserId());
            log.setOperatorName(LoginHelper.getUsername());
            log.setStartTime(now);
            log.setEndTime(now);
            log.setCreateTime(now);
            logMapper.insert(log);
        }
        // 累加触达计数
        delivery.setReachCount((delivery.getReachCount() == null ? 0 : delivery.getReachCount()) + target);
        delivery.setUpdateTime(now);
        deliveryMapper.updateById(delivery);
    }

    /** 生成/刷新链接与二维码源 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public LinkResultDto createLink(Long id, LinkCreateDto dto) {
        SurveyDelivery delivery = requireDelivery(id);
        Date now = new Date();
        SurveyLink link = new SurveyLink();
        link.setLinkNo(generateLinkNo());
        link.setSurveyId(delivery.getSurveyId());
        link.setVersionId(delivery.getVersionId());
        link.setDeliveryId(delivery.getId());
        link.setLinkType(dto == null || dto.getLinkType() == null ? 1 : dto.getLinkType());
        link.setToken(RandomUtil.randomString(32));
        // 链接有效期优先级：入参 > 任务结束时间 > 默认 30 天
        link.setExpireTime(dto != null && dto.getExpireTime() != null ? dto.getExpireTime()
            : (delivery.getEndTime() != null ? delivery.getEndTime() : new Date(now.getTime() + 30L * 86_400_000L)));
        link.setAccessControl(dto == null ? null : dto.getAccessControl());
        // 渠道未指定时取任务渠道列表首个
        link.setChannelCode(dto != null && StringUtils.isNotBlank(dto.getChannelCode()) ? dto.getChannelCode()
            : firstChannel(delivery.getChannelCodes()));
        link.setLang(dto == null ? null : dto.getLang());
        link.setStatus(0);
        link.setCreator(LoginHelper.getUserId());
        link.setUpdater(LoginHelper.getUserId());
        link.setCreateTime(now);
        link.setUpdateTime(now);
        // 对 linkNo.token 做 HMAC-SHA256 签名，作为入口链接校验凭据
        link.setSign(hmac(link.getLinkNo() + "." + link.getToken()));
        linkMapper.insert(link);
        return toLinkResult(link);
    }

    /** 二维码 PNG 字节 */
    @Override
    public byte[] qrcode(Long id) {
        // 复用或补建当前有效链接
        SurveyLink link = resolveOrCreateActiveLink(id);
        String url = toLinkResult(link).getUrl();
        try {
            // 反射调用 hutool 二维码工具生成 300x300 PNG，类缺失时降级为占位图
            Class<?> qrClass = Class.forName("cn.hutool.extra.qrcode.QrCodeUtil");
            Object image = qrClass.getMethod("generate", String.class, int.class, int.class).invoke(null, url, 300, 300);
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            javax.imageio.ImageIO.write((java.awt.image.BufferedImage) image, "png", out);
            return out.toByteArray();
        } catch (Throwable ignored) {
            return placeholderPng(url);
        }
    }

    /** 嵌入代码片段 */
    @Override
    public String embedCode(Long id, String form, Integer height) {
        SurveyLink link = resolveOrCreateActiveLink(id);
        // 高度缺省或过小时回退 640
        int h = height == null || height < 200 ? 640 : height;
        String linkNo = link.getLinkNo();
        String url = baseUrl + "/app/survey/entry/" + linkNo;
        String f = form == null ? "iframe" : form.toLowerCase();
        // 按输出形式生成 JS 脚本 / 超链接 / iframe 三种嵌入片段
        return switch (f) {
            case "js" -> "<div id=\"survey-embed-" + id + "\"></div><script src=\"" + baseUrl
                + "/embed/survey.js?linkNo=" + linkNo + "&height=" + h + "\"></script>";
            case "link" -> "<a href=\"" + url + "\" target=\"_blank\">填写问卷</a>";
            default -> "<iframe src=\"" + url + "\" width=\"100%\" height=\"" + h
                + "\" frameborder=\"0\" allowfullscreen></iframe>";
        };
    }

    /**
     * 取投放任务当前有效链接；不存在时生成并落库一条（供二维码与嵌入代码使用）
     */
    private SurveyLink resolveOrCreateActiveLink(Long deliveryId) {
        // 优先复用最近一条启用状态(0)的链接
        SurveyLink link = linkMapper.selectOne(Wrappers.<SurveyLink>lambdaQuery()
            .eq(SurveyLink::getDeliveryId, deliveryId)
            .eq(SurveyLink::getStatus, 0)
            .orderByDesc(SurveyLink::getId)
            .last("limit 1"));
        if (link != null) {
            return link;
        }
        // 无有效链接时按任务配置补建一条并签名落库
        SurveyDelivery delivery = requireDelivery(deliveryId);
        Date now = new Date();
        SurveyLink created = new SurveyLink();
        created.setLinkNo(generateLinkNo());
        created.setSurveyId(delivery.getSurveyId());
        created.setVersionId(delivery.getVersionId());
        created.setDeliveryId(delivery.getId());
        created.setLinkType(1);
        created.setToken(RandomUtil.randomString(32));
        created.setExpireTime(delivery.getEndTime() != null ? delivery.getEndTime()
            : new Date(now.getTime() + 30L * 86_400_000L));
        created.setChannelCode(firstChannel(delivery.getChannelCodes()));
        created.setStatus(0);
        created.setCreator(LoginHelper.getUserId());
        created.setUpdater(LoginHelper.getUserId());
        created.setCreateTime(now);
        created.setUpdateTime(now);
        created.setSign(hmac(created.getLinkNo() + "." + created.getToken()));
        linkMapper.insert(created);
        return created;
    }

    /** 触达日志分页 */
    @Override
    public Page<SurveyDeliveryLogDto> logPage(DeliveryLogQueryDto query, PageQuery pageQuery) {
        return logMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(query));
    }

    /**
     * 构建触达日志查询条件
     */
    private LambdaQueryWrapper<SurveyDeliveryLog> buildQueryWrapper(DeliveryLogQueryDto query) {
        LambdaQueryWrapper<SurveyDeliveryLog> lqw = Wrappers.lambdaQuery();
        if (query != null) {
            lqw.eq(query.getDeliveryId() != null, SurveyDeliveryLog::getDeliveryId, query.getDeliveryId());
            lqw.like(StringUtils.isNotBlank(query.getChannelCode()), SurveyDeliveryLog::getChannelCode, query.getChannelCode());
            lqw.eq(StringUtils.isNotBlank(query.getAction()), SurveyDeliveryLog::getAction, query.getAction());
            lqw.like(StringUtils.isNotBlank(query.getBatchNo()), SurveyDeliveryLog::getBatchNo, query.getBatchNo());
        }
        lqw.orderByDesc(SurveyDeliveryLog::getId);
        return lqw;
    }

    /** 渠道承载分页 */
    @Override
    public Page<SurveyChannelBindDto> channelPage(SurveyChannelBindDto query, PageQuery pageQuery) {
        return channelBindMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(query));
    }

    /**
     * 构建渠道承载查询条件
     */
    private LambdaQueryWrapper<SurveyChannelBind> buildQueryWrapper(SurveyChannelBindDto query) {
        LambdaQueryWrapper<SurveyChannelBind> lqw = Wrappers.lambdaQuery();
        if (query != null) {
            lqw.eq(query.getId() != null, SurveyChannelBind::getId, query.getId());
            lqw.eq(StringUtils.isNotBlank(query.getChannelCode()), SurveyChannelBind::getChannelCode, query.getChannelCode());
            lqw.eq(query.getSurveyId() != null, SurveyChannelBind::getSurveyId, query.getSurveyId());
            lqw.eq(query.getVersionId() != null, SurveyChannelBind::getVersionId, query.getVersionId());
            lqw.eq(StringUtils.isNotBlank(query.getCarryForm()), SurveyChannelBind::getCarryForm, query.getCarryForm());
            lqw.like(StringUtils.isNotBlank(query.getEmbedConfig()), SurveyChannelBind::getEmbedConfig, query.getEmbedConfig());
            lqw.eq(query.getStatus() != null, SurveyChannelBind::getStatus, query.getStatus());
            lqw.eq(query.getSortOrder() != null, SurveyChannelBind::getSortOrder, query.getSortOrder());
        }
        lqw.orderByAsc(SurveyChannelBind::getSortOrder).orderByDesc(SurveyChannelBind::getId);
        return lqw;
    }

    /** 答卷提交后回写投放计数（达标自动停止）；返回本次是否刚好达到样本目标 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean recordAnswer(Long deliveryId, boolean valid) {
        SurveyDelivery delivery = deliveryMapper.selectById(deliveryId);
        if (delivery == null) {
            return false;
        }
        // 统计总回收量与有效回收量
        delivery.setAnswerCount((delivery.getAnswerCount() == null ? 0 : delivery.getAnswerCount()) + 1);
        if (valid) {
            delivery.setValidAnswerCount((delivery.getValidAnswerCount() == null ? 0 : delivery.getValidAnswerCount()) + 1);
        }
        boolean reached = false;
        // 样本达标按有效回收量判定（§3.0.6.2）
        // 仅投放中任务参与达标判定
        if (Integer.valueOf(2).equals(delivery.getStatus())) {
            // 达到目标样本量或最大样本量均视为达标
            if (delivery.getSampleTarget() != null && delivery.getSampleTarget() > 0
                && delivery.getValidAnswerCount() >= delivery.getSampleTarget()) {
                reached = true;
            }
            if (delivery.getSampleMax() != null && delivery.getSampleMax() > 0
                && delivery.getValidAnswerCount() >= delivery.getSampleMax()) {
                reached = true;
            }
            // 达标后自动置为已达标(4)停止回收
            if (reached) {
                delivery.setStatus(4);
            }
        }
        delivery.setUpdateTime(new Date());
        deliveryMapper.updateById(delivery);
        return reached;
    }

    /** 创建复测投放（工单复测用） */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createRecheck(Long sourceTicketId, Long surveyId, Long versionId, String taskName) {
        // 复测投放固定业务类型=2（复测），并关联来源工单
        SurveyDeliveryDto dto = new SurveyDeliveryDto();
        dto.setSurveyId(surveyId);
        dto.setVersionId(versionId);
        dto.setTaskName(taskName == null ? "复测投放" : taskName);
        dto.setTargetType(1);
        dto.setBizType(2);
        dto.setSourceTicketId(sourceTicketId);
        dto.setTriggerType(1);
        dto.setPeriodType(1);
        return create(dto);
    }

    /** 记录一次批量触达（短信/待办下发，返回批次号） */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public String sendBatch(Long deliveryId, String action, String channelCode, Integer targetCount, String contentSummary) {
        SurveyDelivery delivery = deliveryMapper.selectById(deliveryId);
        if (delivery == null) {
            throw new ServiceException("投放任务不存在");
        }
        Date now = new Date();
        // 批次号：动作 + 时间戳 + 3 位随机数
        String batchNo = action + System.currentTimeMillis() + RandomUtil.randomNumbers(3);
        int target = targetCount == null ? 0 : targetCount;
        SurveyDeliveryLog log = new SurveyDeliveryLog();
        log.setDeliveryId(deliveryId);
        log.setBatchNo(batchNo);
        log.setChannelCode(channelCode);
        log.setAction(action);
        log.setTargetCount(target);
        log.setSuccessCount(target);
        log.setFailCount(0);
        log.setStatus(1);
        // 摘要超长截断为 200 字
        log.setContentSummary(contentSummary == null ? null : contentSummary.length() > 200 ? contentSummary.substring(0, 200) : contentSummary);
        log.setOperatorId(LoginHelper.getUserId());
        log.setOperatorName(LoginHelper.getUsername());
        log.setStartTime(now);
        log.setEndTime(now);
        log.setCreateTime(now);
        logMapper.insert(log);
        // 累加触达计数
        delivery.setReachCount((delivery.getReachCount() == null ? 0 : delivery.getReachCount()) + target);
        delivery.setUpdateTime(now);
        deliveryMapper.updateById(delivery);
        return batchNo;
    }

    /**
     * 获取投放任务实体，不存在或已删除时抛出异常
     */
    private SurveyDelivery requireDelivery(Long id) {
        SurveyDelivery delivery = id == null ? null : deliveryMapper.selectById(id);
        if (delivery == null || Integer.valueOf(9).equals(delivery.getStatus())) {
            throw new ServiceException("投放任务不存在");
        }
        return delivery;
    }

    /**
     * 将投放链接实体组装为链接结果 VO
     */
    private LinkResultDto toLinkResult(SurveyLink link) {
        LinkResultDto dto = new LinkResultDto();
        dto.setId(link.getId());
        dto.setLinkNo(link.getLinkNo());
        dto.setToken(link.getToken());
        dto.setSign(link.getSign());
        dto.setExpireTime(link.getExpireTime());
        String url = baseUrl + "/app/survey/entry/" + link.getLinkNo();
        // 入口 URL 拼接 token 参数
        if (StringUtils.isNotBlank(link.getToken())) {
            url += "?t=" + link.getToken();
        }
        dto.setUrl(url);
        return dto;
    }

    /**
     * 生成投放链接编号（入口码）
     */
    private String generateLinkNo() {
        String date = new SimpleDateFormat("yyyyMMdd").format(new Date());
        // 最多尝试 5 次 4 位随机数，仍冲突时退化为 8 位随机数
        for (int i = 0; i < 5; i++) {
            String no = "OP-" + date + "-" + RandomUtil.randomNumbers(4);
            Long count = linkMapper.selectCount(Wrappers.<SurveyLink>lambdaQuery().eq(SurveyLink::getLinkNo, no));
            if (count == null || count == 0) {
                return no;
            }
        }
        return "OP-" + date + "-" + RandomUtil.randomNumbers(8);
    }

    /**
     * 拆分渠道编码字符串为列表
     */
    private List<String> splitChannels(String channels) {
        List<String> list = new ArrayList<>();
        if (StringUtils.isNotBlank(channels)) {
            for (String s : channels.split(",")) {
                if (StringUtils.isNotBlank(s)) {
                    list.add(s.trim());
                }
            }
        }
        return list;
    }

    /**
     * 取渠道编码列表中的第一个渠道
     */
    private String firstChannel(String channels) {
        List<String> list = splitChannels(channels);
        return list.isEmpty() ? null : list.get(0);
    }

    /**
     * 计算 HMAC 签名
     */
    private String hmac(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(signSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] bytes = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            // 签名异常时返回空签名，不阻断主流程
            return "";
        }
    }

    /** 无 zxing 依赖时的占位图（确定性图案，仅用于展示占位；引入 zxing 后自动生成真实二维码） */
    private byte[] placeholderPng(String content) {
        try {
            int size = 300;
            java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(size, size, java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = image.createGraphics();
            g.setColor(java.awt.Color.WHITE);
            g.fillRect(0, 0, size, size);
            g.setColor(java.awt.Color.BLACK);
            // 基于内容哈希的确定性伪随机点阵 + 三个定位角，保证同一内容图案一致
            int cells = 25;
            int cellSize = size / cells;
            int seed = content.hashCode();
            for (int y = 0; y < cells; y++) {
                for (int x = 0; x < cells; x++) {
                    seed = seed * 1103515245 + 12345;
                    boolean finder = (x < 7 && y < 7) || (x >= cells - 7 && y < 7) || (x < 7 && y >= cells - 7);
                    boolean border = finder && (x % 7 == 0 || y % 7 == 0 || (x % 7 >= 2 && x % 7 <= 4 && y % 7 >= 2 && y % 7 <= 4));
                    boolean dot = ((seed >>> 16) & 1) == 1;
                    if (border || (dot && !finder)) {
                        g.fillRect(x * cellSize, y * cellSize, cellSize, cellSize);
                    }
                }
            }
            g.dispose();
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            javax.imageio.ImageIO.write(image, "png", out);
            return out.toByteArray();
        } catch (Exception e) {
            return new byte[0];
        }
    }
}
