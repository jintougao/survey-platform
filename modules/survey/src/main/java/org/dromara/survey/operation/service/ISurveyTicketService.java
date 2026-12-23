package org.dromara.survey.operation.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.operation.domain.dto.TicketActionDto;
import org.dromara.survey.operation.domain.dto.TicketCandidateDto;
import org.dromara.survey.operation.domain.dto.TicketCreateDto;
import org.dromara.survey.operation.domain.dto.TicketCreateResultDto;
import org.dromara.survey.operation.domain.dto.TicketDetailDto;
import org.dromara.survey.operation.domain.dto.SurveyTicketDto;

import java.util.List;
import java.util.Map;

/**
 * 工单服务
 */
public interface ISurveyTicketService {

    /**
     * 分页查询工单列表（排除已删除）
     */
    Page<SurveyTicketDto> page(SurveyTicketDto query, PageQuery pageQuery);

    /**
     * 查询工单详情（含流转记录与来源记录）
     */
    TicketDetailDto detail(Long id);

    /** 创建工单（§3.0.4 C：dedup_key 幂等，命中已有工单返回 existing/closed 标记） */
    TicketCreateResultDto create(TicketCreateDto dto);

    /**
     * 修改工单信息（含期限调整流转记录）
     */
    void update(SurveyTicketDto dto, TicketActionDto action);

    /**
     * 开始整改（状态 0/3 → 1）
     */
    void start(Long id, TicketActionDto action);

    /**
     * 提交整改反馈（状态 1/3 → 2）
     */
    void submit(Long id, TicketActionDto action);

    /**
     * 审批通过并闭环工单（状态 2 → 4）
     */
    void approve(Long id, TicketActionDto action);

    /**
     * 驳回整改反馈（状态 2 → 3）
     */
    void reject(Long id, TicketActionDto action);

    /**
     * 已阅通知工单（通知工单已阅即闭环）
     */
    void read(Long id);

    /**
     * 查询工单流转记录
     */
    List<SurveyTicketDto> flow(Long id);

    /**
     * 合并来源工单到当前工单
     */
    void merge(Long id, Long sourceTicketId);

    /**
     * 发起复测投放并记录复测状态
     */
    Long recheck(Long id, Long surveyId, Long versionId, String taskName);

    /**
     * 查询工单复测进度
     */
    Map<String, Object> recheckProgress(Long id);

    /**
     * 补推工单闭环事件
     */
    void resendWebhook(Long id);

    /**
     * 查询待建单候选列表（低分有效答卷）
     */
    List<TicketCandidateDto> candidates();
}
