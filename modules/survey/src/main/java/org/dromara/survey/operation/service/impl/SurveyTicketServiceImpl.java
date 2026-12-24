package org.dromara.survey.operation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.helper.DataPermissionHelper;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.survey.collect.domain.SurveyAnswer;
import org.dromara.survey.collect.mapper.SurveyAnswerMapper;
import org.dromara.survey.collect.service.ISurveyDeliveryService;
import org.dromara.survey.integration.domain.SurveyEventOutbox;
import org.dromara.survey.integration.mapper.SurveyEventOutboxMapper;
import org.dromara.survey.operation.domain.SurveyTicket;
import org.dromara.survey.operation.domain.SurveyTicketFlow;
import org.dromara.survey.operation.domain.SurveyTicketSource;
import org.dromara.survey.operation.mapper.SurveyTicketFlowMapper;
import org.dromara.survey.operation.mapper.SurveyTicketMapper;
import org.dromara.survey.operation.mapper.SurveyTicketSourceMapper;
import org.dromara.survey.operation.service.ISurveyTicketService;
import org.dromara.survey.operation.domain.dto.SurveyTicketDto;
import org.dromara.survey.operation.domain.dto.SurveyTicketFlowDto;
import org.dromara.survey.operation.domain.dto.SurveyTicketSourceDto;
import org.dromara.survey.operation.domain.dto.TicketActionDto;
import org.dromara.survey.operation.domain.dto.TicketCandidateDto;
import org.dromara.survey.operation.domain.dto.TicketCreateDto;
import org.dromara.survey.operation.domain.dto.TicketCreateResultDto;
import org.dromara.survey.operation.domain.dto.TicketDetailDto;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 工单服务实现
 * <p>状态：0 初始 1 整改中 2 闭环审批中 3 退回 4 已闭环 9 作废</p>
 */
@Service
@RequiredArgsConstructor
public class SurveyTicketServiceImpl implements ISurveyTicketService {

    private final SurveyTicketMapper ticketMapper;
    private final SurveyTicketFlowMapper flowMapper;
    private final SurveyTicketSourceMapper sourceMapper;
    private final SurveyAnswerMapper answerMapper;
    private final ISurveyDeliveryService deliveryService;
    private final SurveyEventOutboxMapper outboxMapper;

    /**
     * 分页查询工单列表（排除已删除）
     */
    @Override
    public Page<SurveyTicketDto> page(SurveyTicketDto query, PageQuery pageQuery) {
        // 工单列表按数据权限过滤（责任科室/创建人或处理人）
        Page<SurveyTicket> page = ticketMapper.selectPageDataScope(pageQuery.build(), buildQueryWrapper(query));
        Page<SurveyTicketDto> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        List<SurveyTicketDto> records = new ArrayList<>();
        for (SurveyTicket entity : page.getRecords()) {
            records.add(toDto(entity));
        }
        result.setRecords(records);
        return result;
    }

    /**
     * 构建工单列表查询条件
     */
    private LambdaQueryWrapper<SurveyTicket> buildQueryWrapper(SurveyTicketDto query) {
        LambdaQueryWrapper<SurveyTicket> lqw = Wrappers.lambdaQuery();
        // 排除已作废（status=9）的工单
        lqw.ne(SurveyTicket::getStatus, 9);
        if (query != null) {
            lqw.eq(query.getId() != null, SurveyTicket::getId, query.getId());
            lqw.like(StringUtils.isNotBlank(query.getTicketNo()), SurveyTicket::getTicketNo, query.getTicketNo());
            lqw.eq(query.getTicketType() != null, SurveyTicket::getTicketType, query.getTicketType());
            lqw.like(StringUtils.isNotBlank(query.getTitle()), SurveyTicket::getTitle, query.getTitle());
            lqw.eq(query.getRespDeptId() != null, SurveyTicket::getRespDeptId, query.getRespDeptId());
            lqw.like(StringUtils.isNotBlank(query.getRespDeptName()), SurveyTicket::getRespDeptName, query.getRespDeptName());
            lqw.eq(query.getDueDate() != null, SurveyTicket::getDueDate, query.getDueDate());
            lqw.eq(query.getPriority() != null, SurveyTicket::getPriority, query.getPriority());
            lqw.eq(query.getSourceType() != null, SurveyTicket::getSourceType, query.getSourceType());
            lqw.eq(query.getSourceRefId() != null, SurveyTicket::getSourceRefId, query.getSourceRefId());
            lqw.like(StringUtils.isNotBlank(query.getSourceDesc()), SurveyTicket::getSourceDesc, query.getSourceDesc());
            lqw.like(StringUtils.isNotBlank(query.getRequirement()), SurveyTicket::getRequirement, query.getRequirement());
            lqw.eq(query.getStatus() != null, SurveyTicket::getStatus, query.getStatus());
            lqw.eq(query.getProcessorId() != null, SurveyTicket::getProcessorId, query.getProcessorId());
            lqw.like(StringUtils.isNotBlank(query.getProcessorName()), SurveyTicket::getProcessorName, query.getProcessorName());
            lqw.eq(query.getSubmitterId() != null, SurveyTicket::getSubmitterId, query.getSubmitterId());
            lqw.like(StringUtils.isNotBlank(query.getSubmitterName()), SurveyTicket::getSubmitterName, query.getSubmitterName());
            lqw.eq(query.getClosedTime() != null, SurveyTicket::getClosedTime, query.getClosedTime());
            lqw.like(StringUtils.isNotBlank(query.getIssueTag()), SurveyTicket::getIssueTag, query.getIssueTag());
            lqw.eq(query.getSourceCount() != null, SurveyTicket::getSourceCount, query.getSourceCount());
            lqw.eq(query.getParentTicketId() != null, SurveyTicket::getParentTicketId, query.getParentTicketId());
            if (query.getOverdueFlag() != null) {
                Date now = new Date();
                if (Integer.valueOf(1).equals(query.getOverdueFlag())) {
                    // 超期：未闭环工单按 due_date 动态判定（已过截止时间），已闭环/作废工单按落库的 overdue_flag 判定
                    lqw.and(w -> w.nested(n -> n.isNotNull(SurveyTicket::getDueDate)
                            .lt(SurveyTicket::getDueDate, now)
                            .notIn(SurveyTicket::getStatus, List.of(4, 9)))
                        .or(o -> o.in(SurveyTicket::getStatus, List.of(4, 9))
                            .eq(SurveyTicket::getOverdueFlag, 1)));
                } else {
                    // 未超期：未闭环且未过截止时间（含无截止日期），或已闭环/作废且未标记超期
                    lqw.and(w -> w.nested(n -> n.notIn(SurveyTicket::getStatus, List.of(4, 9))
                            .and(d -> d.isNull(SurveyTicket::getDueDate)
                                .or().ge(SurveyTicket::getDueDate, now)))
                        .or(o -> o.in(SurveyTicket::getStatus, List.of(4, 9))
                            .and(f -> f.isNull(SurveyTicket::getOverdueFlag)
                                .or().ne(SurveyTicket::getOverdueFlag, 1))));
                }
            }
            lqw.eq(query.getEscalatedFlag() != null, SurveyTicket::getEscalatedFlag, query.getEscalatedFlag());
            lqw.eq(query.getEscalateTime() != null, SurveyTicket::getEscalateTime, query.getEscalateTime());
            lqw.eq(query.getRecheckFlag() != null, SurveyTicket::getRecheckFlag, query.getRecheckFlag());
            lqw.eq(query.getRecheckStatus() != null, SurveyTicket::getRecheckStatus, query.getRecheckStatus());
            lqw.eq(query.getRecheckDeliveryId() != null, SurveyTicket::getRecheckDeliveryId, query.getRecheckDeliveryId());
            lqw.eq(query.getRecheckResult() != null, SurveyTicket::getRecheckResult, query.getRecheckResult());
            lqw.like(StringUtils.isNotBlank(query.getRecheckMetricJson()), SurveyTicket::getRecheckMetricJson, query.getRecheckMetricJson());
            lqw.eq(query.getRecheckTime() != null, SurveyTicket::getRecheckTime, query.getRecheckTime());
        }
        // 按主键倒序返回最新工单
        lqw.orderByDesc(SurveyTicket::getId);
        return lqw;
    }

    /**
     * 查询工单详情（含流转记录与来源记录）
     */
    @Override
    public TicketDetailDto detail(Long id) {
        SurveyTicket ticket = requireTicket(id);
        TicketDetailDto dto = new TicketDetailDto();
        dto.setTicket(toDto(ticket));
        List<SurveyTicketFlowDto> flows = new ArrayList<>();
        for (SurveyTicketFlow flow : flowMapper.selectList(Wrappers.<SurveyTicketFlow>lambdaQuery()
            .eq(SurveyTicketFlow::getTicketId, id).orderByAsc(SurveyTicketFlow::getId))) {
            flows.add(MapstructUtils.convert(flow, SurveyTicketFlowDto.class));
        }
        dto.setFlows(flows);
        List<SurveyTicketSourceDto> sources = new ArrayList<>();
        for (SurveyTicketSource source : sourceMapper.selectList(Wrappers.<SurveyTicketSource>lambdaQuery()
            .eq(SurveyTicketSource::getTicketId, id).orderByAsc(SurveyTicketSource::getId))) {
            sources.add(MapstructUtils.convert(source, SurveyTicketSourceDto.class));
        }
        dto.setSources(sources);
        return dto;
    }

    /** 创建工单（§3.0.4 C：dedup_key 幂等，命中已有工单返回 existing/closed 标记） */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public TicketCreateResultDto create(TicketCreateDto dto) {
        if (dto == null || StringUtils.isBlank(dto.getTitle())) {
            throw new ServiceException("工单标题不能为空");
        }
        // [主流程闭环] 差评答卷来源仅允许有效答卷（valid_flag=1 ∧ status=1 ∧ enable=0）建单
        if (Integer.valueOf(4).equals(dto.getSourceType()) && dto.getSourceRefId() != null) {
            SurveyAnswer answer = answerMapper.selectById(dto.getSourceRefId());
            if (answer == null || !Integer.valueOf(0).equals(answer.getEnable())
                || !Integer.valueOf(1).equals(answer.getStatus())
                || !Integer.valueOf(1).equals(answer.getValidFlag())) {
                throw new ServiceException("无效答卷不得用于建单");
            }
        }
        String dedupKey = null;
        if (StringUtils.isNotBlank(dto.getRuleCode()) && dto.getSourceType() != null && dto.getSourceRefId() != null) {
            // 规则触发建单：去重键 = 规则码:来源类型:来源ID
            dedupKey = dto.getRuleCode() + ":" + dto.getSourceType() + ":" + dto.getSourceRefId();
        } else if (StringUtils.isNotBlank(dto.getIdempotencyKey())) {
            // 手工建单幂等键 MANUAL:{requestKey}（§3.0.4 A 表 R05）
            dedupKey = "MANUAL:" + dto.getIdempotencyKey().trim();
        }
        if (dedupKey != null) {
            // 幂等命中：直接返回已有工单结果（existing=true，已闭环时 closed=true）
            TicketCreateResultDto hit = findExistingByDedupKey(dedupKey);
            if (hit != null) {
                return hit;
            }
        }
        // 默认值：类型 1、优先级 1、来源 1、期限默认 7 天，初始状态 0（初始）
        Date now = new Date();
        Long userId = LoginHelper.getUserId();
        SurveyTicket ticket = new SurveyTicket();
        ticket.setTicketNo(generateTicketNo());
        ticket.setTicketType(dto.getTicketType() == null ? 1 : dto.getTicketType());
        ticket.setTitle(dto.getTitle());
        ticket.setRespDeptId(dto.getRespDeptId());
        ticket.setRespDeptName(dto.getRespDeptName());
        ticket.setDueDate(dto.getDueDate() != null ? dto.getDueDate()
            : new Date(now.getTime() + 7L * 86_400_000L));
        ticket.setPriority(dto.getPriority() == null ? 1 : dto.getPriority());
        ticket.setSourceType(dto.getSourceType() == null ? 1 : dto.getSourceType());
        ticket.setSourceRefId(dto.getSourceRefId());
        ticket.setSourceDesc(dto.getSourceDesc());
        ticket.setRequirement(dto.getRequirement());
        ticket.setProcessorId(dto.getProcessorId());
        ticket.setProcessorName(dto.getProcessorName());
        ticket.setSubmitterId(userId);
        ticket.setSubmitterName(LoginHelper.getUsername() == null ? "SYSTEM" : LoginHelper.getUsername());
        ticket.setIssueTag(dto.getIssueTag());
        ticket.setSourceCount(1);
        ticket.setStatus(0);
        ticket.setOverdueFlag(0);
        ticket.setEscalatedFlag(0);
        ticket.setRecheckFlag(dto.getRecheckFlag() == null ? 0 : dto.getRecheckFlag());
        ticket.setRecheckStatus(0);
        ticket.setCreator(userId);
        ticket.setUpdater(userId);
        ticket.setCreateTime(now);
        ticket.setUpdateTime(now);
        ticketMapper.insert(ticket);

        // 写入来源明细并携带去重键，由唯一索引兜底并发幂等
        SurveyTicketSource source = new SurveyTicketSource();
        source.setTicketId(ticket.getId());
        source.setSourceType(ticket.getSourceType());
        source.setSourceRefId(ticket.getSourceRefId());
        source.setSourceDesc(ticket.getSourceDesc());
        source.setTriggerRuleCode(dto.getRuleCode());
        source.setDedupKey(dedupKey);
        source.setMerged(0);
        source.setCreateTime(now);
        try {
            sourceMapper.insert(source);
        } catch (DuplicateKeyException e) {
            // 并发建单唯一索引冲突：撤销本次新建工单，按 dedup_key 重查返回已有工单（不抛 500，§3.0.4 C.3）
            ticketMapper.deleteById(ticket.getId());
            TicketCreateResultDto hit = dedupKey == null ? null : findExistingByDedupKey(dedupKey);
            if (hit != null) {
                return hit;
            }
            throw e;
        }

        // 记录建单流转并返回新建结果
        recordFlow(ticket.getId(), "CREATE", null, dto.getRequirement(), null);
        return buildCreateResult(ticket.getId(), false, false);
    }

    /**
     * 按去重键查找已有工单来源（幂等命中时返回已存在结果）
     */
    private TicketCreateResultDto findExistingByDedupKey(String dedupKey) {
        SurveyTicketSource existSource = sourceMapper.selectOne(Wrappers.<SurveyTicketSource>lambdaQuery()
            .eq(SurveyTicketSource::getDedupKey, dedupKey).last("limit 1"));
        if (existSource == null || existSource.getTicketId() == null) {
            return null;
        }
        // 内部幂等去重查询忽略数据权限：需按去重键全局判断是否已有工单
        SurveyTicket existTicket = DataPermissionHelper.ignore(() -> ticketMapper.selectById(existSource.getTicketId()));
        boolean closed = existTicket != null && Integer.valueOf(4).equals(existTicket.getStatus());
        return buildCreateResult(existSource.getTicketId(), true, closed);
    }

    /**
     * 构造工单创建结果
     */
    private TicketCreateResultDto buildCreateResult(Long ticketId, boolean existing, boolean closed) {
        TicketCreateResultDto result = new TicketCreateResultDto();
        result.setTicketId(ticketId);
        result.setExisting(existing);
        result.setClosed(closed);
        return result;
    }

    /**
     * 修改工单信息（忽略状态与编号，期限变更写入流转记录）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(SurveyTicketDto dto, TicketActionDto action) {
        SurveyTicket exist = requireTicket(dto.getId());
        SurveyTicket update = MapstructUtils.convert(dto, SurveyTicket.class);
        update.setStatus(exist.getStatus());
        update.setTicketNo(exist.getTicketNo());
        update.setUpdater(LoginHelper.getUserId());
        update.setUpdateTime(new Date());
        ticketMapper.updateById(update);
        // 期限发生变化时追加期限调整流转记录
        if (!Objects.equals(exist.getDueDate(), update.getDueDate())) {
            recordFlow(exist.getId(), "DUE_DATE_CHANGE", null,
                "期限调整为:" + (update.getDueDate() == null ? "无" :
                    new SimpleDateFormat("yyyy-MM-dd").format(update.getDueDate())), null);
        }
    }

    /**
     * 开始整改（状态 0/3 → 1）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void start(Long id, TicketActionDto action) {
        SurveyTicket ticket = requireTicket(id);
        // 仅初始（0）或退回（3）状态可开始整改
        if (!Integer.valueOf(0).equals(ticket.getStatus()) && !Integer.valueOf(3).equals(ticket.getStatus())) {
            throw new ServiceException("当前状态不可开始整改");
        }
        // 状态流转 0/3 → 1，同时按截止时间刷新超期标记
        ticket.setStatus(1);
        refreshOverdue(ticket);
        ticket.setUpdater(LoginHelper.getUserId());
        ticket.setUpdateTime(new Date());
        ticketMapper.updateById(ticket);
        recordFlow(id, "START_RECTIFY", action == null ? null : action.getOpinion(), null, null);
    }

    /**
     * 提交整改反馈（状态 1/3 → 2）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submit(Long id, TicketActionDto action) {
        SurveyTicket ticket = requireTicket(id);
        // 仅整改中（1）或退回（3）状态可提交整改反馈
        if (!Integer.valueOf(1).equals(ticket.getStatus()) && !Integer.valueOf(3).equals(ticket.getStatus())) {
            throw new ServiceException("当前状态不可提交整改反馈");
        }
        // 状态流转 1/3 → 2（进入闭环审批），流转记录携带整改附件
        ticket.setStatus(2);
        ticket.setUpdater(LoginHelper.getUserId());
        ticket.setUpdateTime(new Date());
        ticketMapper.updateById(ticket);
        recordFlow(id, "SUBMIT_RECTIFY", action == null ? null : action.getOpinion(), null,
            action == null ? null : action.getAttachments());
    }

    /**
     * 审批通过并闭环工单（状态 2 → 4，需复测时置为待复测）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approve(Long id, TicketActionDto action) {
        SurveyTicket ticket = requireTicket(id);
        // 仅闭环审批中（2）状态可审批通过
        if (!Integer.valueOf(2).equals(ticket.getStatus())) {
            throw new ServiceException("当前状态不可审批通过");
        }
        // 审批通过闭环（2 → 4）并记录闭环时间；需复测时置复测状态为待复测（1）
        ticket.setStatus(4);
        ticket.setClosedTime(new Date());
        if (Integer.valueOf(1).equals(ticket.getRecheckFlag())) {
            ticket.setRecheckStatus(1);
        }
        ticket.setUpdater(LoginHelper.getUserId());
        ticket.setUpdateTime(new Date());
        ticketMapper.updateById(ticket);
        recordFlow(id, "APPROVE", action == null ? null : action.getOpinion(), null, null);
        // 与工单状态更新同事务写入 ticket.closed Outbox，提交后由定时任务投递
        publishClosedEvent(ticket);
    }

    /**
     * 驳回整改反馈（状态 2 → 3，驳回意见必填）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reject(Long id, TicketActionDto action) {
        SurveyTicket ticket = requireTicket(id);
        // 仅闭环审批中（2）状态可驳回
        if (!Integer.valueOf(2).equals(ticket.getStatus())) {
            throw new ServiceException("当前状态不可驳回");
        }
        // 驳回意见必填，缺失时拒绝操作
        if (action == null || StringUtils.isBlank(action.getOpinion())) {
            throw new ServiceException("驳回意见必填");
        }
        // 状态流转 2 → 3（退回），并将驳回意见写入流转
        ticket.setStatus(3);
        ticket.setUpdater(LoginHelper.getUserId());
        ticket.setUpdateTime(new Date());
        ticketMapper.updateById(ticket);
        recordFlow(id, "REJECT", action.getOpinion(), null, null);
    }

    /**
     * 已阅通知工单（通知工单已阅即闭环并发布闭环事件）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void read(Long id) {
        SurveyTicket ticket = requireTicket(id);
        // 通知工单（ticketType=2）已阅即闭环；其它类型工单仅记录已阅流转
        if (Integer.valueOf(2).equals(ticket.getTicketType())) {
            ticket.setStatus(4);
            ticket.setClosedTime(new Date());
            ticket.setUpdater(LoginHelper.getUserId());
            ticket.setUpdateTime(new Date());
            ticketMapper.updateById(ticket);
            // 通知工单已阅即闭环，同步写 ticket.closed Outbox（§3.11.6）
            publishClosedEvent(ticket);
        }
        recordFlow(id, "READ", null, null, null);
    }

    /**
     * 查询工单流转记录
     */
    @Override
    public List<SurveyTicketDto> flow(Long id) {
        requireTicket(id);
        List<SurveyTicketDto> result = new ArrayList<>();
        result.add(toDto(requireTicket(id)));
        return result;
    }

    /**
     * 合并来源工单到当前工单
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void merge(Long id, Long sourceTicketId) {
        SurveyTicket target = requireTicket(id);
        SurveyTicket source = requireTicket(sourceTicketId);
        // 已闭环工单不可作为合并目标；不能合并自身
        if (Integer.valueOf(4).equals(target.getStatus())) {
            throw new ServiceException("已闭环工单不可合并");
        }
        if (id.equals(sourceTicketId)) {
            throw new ServiceException("不能合并自身");
        }
        Date now = new Date();
        // 写入合并来源记录（去重键拼接 nanoTime 避免重复）并标记 merged=1
        SurveyTicketSource merged = new SurveyTicketSource();
        merged.setTicketId(id);
        merged.setSourceType(source.getSourceType());
        merged.setSourceRefId(source.getSourceRefId());
        merged.setSourceDesc(source.getSourceDesc());
        merged.setDedupKey("MERGE:" + id + ":" + sourceTicketId + ":" + System.nanoTime());
        merged.setMerged(1);
        merged.setCreateTime(now);
        sourceMapper.insert(merged);
        // 目标工单累加来源数并补齐问题标签
        target.setSourceCount((target.getSourceCount() == null ? 1 : target.getSourceCount()) + 1);
        target.setIssueTag(StringUtils.isNotBlank(target.getIssueTag()) ? target.getIssueTag() : source.getIssueTag());
        target.setUpdater(LoginHelper.getUserId());
        target.setUpdateTime(now);
        ticketMapper.updateById(target);
        // 来源工单置为作废（9）并记录合并流转
        source.setStatus(9);
        source.setUpdater(LoginHelper.getUserId());
        source.setUpdateTime(now);
        ticketMapper.updateById(source);
        recordFlow(id, "MERGE", null, "合并来源工单:" + source.getTicketNo(), null);
    }

    /**
     * 发起复测投放并记录复测状态
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long recheck(Long id, Long surveyId, Long versionId, String taskName) {
        SurveyTicket ticket = requireTicket(id);
        // 已闭环工单无需复测
        if (Integer.valueOf(4).equals(ticket.getStatus())) {
            throw new ServiceException("已闭环工单无需复测");
        }
        // 创建复测投放任务并回写复测标记、待复测状态与投放ID
        Long deliveryId = deliveryService.createRecheck(id, surveyId, versionId, taskName);
        ticket.setRecheckFlag(1);
        ticket.setRecheckStatus(1);
        ticket.setRecheckDeliveryId(deliveryId);
        ticket.setUpdater(LoginHelper.getUserId());
        ticket.setUpdateTime(new Date());
        ticketMapper.updateById(ticket);
        // 记录复测流转
        recordFlow(id, "RECHECK", null, "发起复测投放:" + deliveryId, null);
        return deliveryId;
    }

    /**
     * 查询工单复测进度
     */
    @Override
    public Map<String, Object> recheckProgress(Long id) {
        SurveyTicket ticket = requireTicket(id);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ticketId", id);
        result.put("recheckFlag", ticket.getRecheckFlag());
        result.put("recheckStatus", ticket.getRecheckStatus());
        result.put("recheckDeliveryId", ticket.getRecheckDeliveryId());
        result.put("recheckResult", ticket.getRecheckResult());
        result.put("recheckMetricJson", ticket.getRecheckMetricJson());
        result.put("recheckTime", ticket.getRecheckTime());
        return result;
    }

    /**
     * 补推已闭环工单的闭环事件
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resendWebhook(Long id) {
        SurveyTicket ticket = requireTicket(id);
        // 人工补推仅针对已闭环工单的 ticket.closed 事件（§3.11.6）
        if (!Integer.valueOf(4).equals(ticket.getStatus())) {
            throw new ServiceException("工单未闭环，不能补推闭环事件");
        }
        publishClosedEvent(ticket);
    }

    /**
     * 查询待建单候选列表（低分有效答卷）
     */
    @Override
    public List<TicketCandidateDto> candidates() {
        // 仅有效答卷（§3.7.5）：valid_flag=1 ∧ status=1 ∧ enable=0；无效/作废/软删永不进入待建单候选
        List<SurveyAnswer> lowAnswers = answerMapper.selectList(Wrappers.<SurveyAnswer>lambdaQuery()
            .eq(SurveyAnswer::getEnable, 0)
            .eq(SurveyAnswer::getStatus, 1)
            .eq(SurveyAnswer::getValidFlag, 1)
            .le(SurveyAnswer::getSatisfactionScore, new BigDecimal("60"))
            .orderByDesc(SurveyAnswer::getSubmitTime)
            .last("limit 50"));
        if (lowAnswers.isEmpty()) {
            return List.of();
        }
        // 已作为差评来源（sourceType=4）建过单的答卷 ID，用于剔除重复候选
        Set<Long> existing = new HashSet<>();
        for (SurveyTicketSource source : sourceMapper.selectList(Wrappers.<SurveyTicketSource>lambdaQuery()
            .eq(SurveyTicketSource::getSourceType, 4))) {
            if (source.getSourceRefId() != null) {
                existing.add(source.getSourceRefId());
            }
        }
        List<TicketCandidateDto> result = new ArrayList<>();
        for (SurveyAnswer answer : lowAnswers) {
            if (existing.contains(answer.getId())) {
                continue;
            }
            // 组装候选信息：责任科室优先取就诊科室，缺省回退答卷归属科室
            TicketCandidateDto dto = new TicketCandidateDto();
            dto.setSourceType(4);
            dto.setSourceRefId(answer.getId());
            dto.setRuleCode("R01");
            dto.setReasonLabel("差评答卷（满意度 " + answer.getSatisfactionScore() + "）");
            dto.setSourceDesc("答卷#" + answer.getId() + " 满意度 " + answer.getSatisfactionScore());
            dto.setSurveyId(answer.getSurveyId());
            dto.setDeptId(answer.getVisitDeptId() != null ? answer.getVisitDeptId() : answer.getDeptId());
            dto.setDeptName(answer.getVisitDeptName() != null ? answer.getVisitDeptName() : answer.getDeptName());
            result.add(dto);
        }
        return result;
    }

    /**
     * 写入 ticket.closed Outbox（与工单流转同事务，事务提交后由定时任务投递 Webhook，§3.11.6）
     */
    private void publishClosedEvent(SurveyTicket ticket) {
        // 负载包含工单ID、工单号、闭环时间与责任科室；待发送（0）且 next_retry_time 置为当前以便立即投递
        SurveyEventOutbox outbox = new SurveyEventOutbox();
        outbox.setEventType("ticket.closed");
        outbox.setAggregateId(String.valueOf(ticket.getId()));
        outbox.setPayload("{\"ticketId\":" + ticket.getId()
            + ",\"ticketNo\":\"" + ticket.getTicketNo() + "\""
            + ",\"closedTime\":" + (ticket.getClosedTime() == null ? "null" : ticket.getClosedTime().getTime())
            + ",\"respDeptId\":" + (ticket.getRespDeptId() == null ? "null" : ticket.getRespDeptId())
            + "}");
        outbox.setStatus(0);
        outbox.setRetryCount(0);
        outbox.setNextRetryTime(new Date());
        outbox.setCreateTime(new Date());
        outboxMapper.insert(outbox);
    }

    /**
     * 根据截止时间刷新工单超期标记
     */
    private void refreshOverdue(SurveyTicket ticket) {
        // 截止时间已过则标记超期（overdueFlag=1）
        if (ticket.getDueDate() != null && new Date().after(ticket.getDueDate())) {
            ticket.setOverdueFlag(1);
        }
    }

    /**
     * 记录工单流转；非审批动作传 remark，无审批意见时写入 opinion 字段保留说明
     */
    private void recordFlow(Long ticketId, String action, String opinion, String remark, String attachments) {
        SurveyTicketFlow flow = new SurveyTicketFlow();
        flow.setTicketId(ticketId);
        flow.setAction(action);
        Long actorId = LoginHelper.getUserId();
        flow.setActorId(actorId);
        // 无登录上下文（自动建单/开放接口）时操作人记为 SYSTEM（§3.0.4 C.6）
        flow.setActorName(LoginHelper.getUsername() == null ? "SYSTEM" : LoginHelper.getUsername());
        flow.setOpinion(opinion != null ? opinion : remark);
        flow.setAttachments(attachments);
        flow.setCreateTime(new Date());
        flowMapper.insert(flow);
    }

    /**
     * 获取工单实体，不存在、已作废或超出数据权限时抛出异常
     */
    private SurveyTicket requireTicket(Long id) {
        // 工单详情与流转操作按数据权限校验可见性（责任科室/创建人或处理人）
        SurveyTicket ticket = id == null ? null : ticketMapper.selectByIdDataScope(id);
        // 不存在或已作废（status=9）视为无效工单
        if (ticket == null || Integer.valueOf(9).equals(ticket.getStatus())) {
            throw new ServiceException("工单不存在");
        }
        return ticket;
    }

    /**
     * 生成工单号（TK + 日期 + 当日序号）
     */
    private String generateTicketNo() {
        String date = new SimpleDateFormat("yyyyMMdd").format(new Date());
        // 按当日已建工单数递增当日序号，形如 TKyyyyMMdd0001（编号生成需全量计数，忽略数据权限）
        Long count = DataPermissionHelper.ignore(() -> ticketMapper.selectCount(Wrappers.<SurveyTicket>lambdaQuery()
            .likeRight(SurveyTicket::getTicketNo, "TK" + date)));
        long seq = (count == null ? 0 : count) + 1;
        return "TK" + date + String.format("%04d", seq);
    }

    /**
     * 工单实体转 DTO（未闭环时动态计算超期标记）
     */
    private SurveyTicketDto toDto(SurveyTicket entity) {
        SurveyTicketDto dto = MapstructUtils.convert(entity, SurveyTicketDto.class);
        // 未闭环工单的超期标记按当前时间动态计算，避免落库值过期
        if (dto != null && entity.getDueDate() != null
            && !Integer.valueOf(4).equals(entity.getStatus())
            && !Integer.valueOf(9).equals(entity.getStatus())) {
            dto.setOverdueFlag(new Date().after(entity.getDueDate()) ? 1 : 0);
        }
        return dto;
    }
}
