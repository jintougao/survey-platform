package org.dromara.survey.collect.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.collect.domain.dto.DeliveryLogQueryDto;
import org.dromara.survey.collect.domain.dto.DeliveryTriggerDto;
import org.dromara.survey.collect.domain.dto.LinkCreateDto;
import org.dromara.survey.collect.domain.dto.LinkResultDto;
import org.dromara.survey.collect.domain.dto.SurveyChannelBindDto;
import org.dromara.survey.collect.domain.dto.SurveyDeliveryDto;
import org.dromara.survey.collect.domain.dto.SurveyDeliveryLogDto;

import java.util.List;

/**
 * 投放任务服务
 */
public interface ISurveyDeliveryService {

    /**
     * 分页查询投放任务列表
     */
    Page<SurveyDeliveryDto> page(SurveyDeliveryDto query, PageQuery pageQuery);

    /**
     * 查询投放任务详情
     */
    SurveyDeliveryDto detail(Long id);

    /**
     * 新建投放任务
     */
    Long create(SurveyDeliveryDto dto);

    /**
     * 修改投放任务
     */
    void update(SurveyDeliveryDto dto);

    /**
     * 删除投放任务
     */
    void remove(List<Long> ids);

    /** 立即投放 */
    void start(Long id);

    /** 停止投放 */
    void stop(Long id);

    /** 恢复投放（窗口内） */
    void resume(Long id);

    /** 手动下发（记录触达日志） */
    void trigger(Long id, DeliveryTriggerDto dto);

    /** 生成/刷新链接与二维码源 */
    LinkResultDto createLink(Long id, LinkCreateDto dto);

    /** 二维码 PNG 字节 */
    byte[] qrcode(Long id);

    /** 嵌入代码片段 */
    String embedCode(Long id, String form, Integer height);

    /** 触达日志分页 */
    Page<SurveyDeliveryLogDto> logPage(DeliveryLogQueryDto query, PageQuery pageQuery);

    /** 渠道承载分页 */
    Page<SurveyChannelBindDto> channelPage(SurveyChannelBindDto query, PageQuery pageQuery);

    /** 答卷提交后回写投放计数（达标自动停止）；返回本次是否刚好达到样本目标 */
    boolean recordAnswer(Long deliveryId, boolean valid);

    /** 记录一次批量触达（短信/待办下发，返回批次号） */
    String sendBatch(Long deliveryId, String action, String channelCode, Integer targetCount, String contentSummary);

    /** 创建复测投放（工单复测用） */
    Long createRecheck(Long sourceTicketId, Long surveyId, Long versionId, String taskName);
}
