package org.dromara.survey.operation.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.operation.service.dto.TicketActionDto;
import org.dromara.survey.operation.service.dto.TicketCandidateDto;
import org.dromara.survey.operation.service.dto.TicketCreateDto;
import org.dromara.survey.operation.service.dto.TicketCreateResultDto;
import org.dromara.survey.operation.service.dto.TicketDetailDto;
import org.dromara.survey.operation.service.dto.SurveyTicketDto;

import java.util.List;
import java.util.Map;

/**
 * 工单服务
 */
public interface ISurveyTicketService {

    Page<SurveyTicketDto> page(SurveyTicketDto query, PageQuery pageQuery);

    TicketDetailDto detail(Long id);

    /** 创建工单（§3.0.4 C：dedup_key 幂等，命中已有工单返回 existing/closed 标记） */
    TicketCreateResultDto create(TicketCreateDto dto);

    void update(SurveyTicketDto dto, TicketActionDto action);

    void start(Long id, TicketActionDto action);

    void submit(Long id, TicketActionDto action);

    void approve(Long id, TicketActionDto action);

    void reject(Long id, TicketActionDto action);

    void read(Long id);

    List<SurveyTicketDto> flow(Long id);

    void merge(Long id, Long sourceTicketId);

    Long recheck(Long id, Long surveyId, Long versionId, String taskName);

    Map<String, Object> recheckProgress(Long id);

    void resendWebhook(Long id);

    List<TicketCandidateDto> candidates();
}
