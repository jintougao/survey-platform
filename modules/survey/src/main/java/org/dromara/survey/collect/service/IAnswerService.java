package org.dromara.survey.collect.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.collect.service.dto.AnswerDetailDto;
import org.dromara.survey.collect.service.dto.AnswerDraftDto;
import org.dromara.survey.collect.service.dto.AnswerExportDto;
import org.dromara.survey.collect.service.dto.AnswerMetricsDto;
import org.dromara.survey.collect.service.dto.AnswerQueryDto;
import org.dromara.survey.collect.service.dto.AnswerSubmitDto;
import org.dromara.survey.collect.service.dto.PoolStatsDto;
import org.dromara.survey.collect.service.dto.AnswerSubmitResultDto;
import org.dromara.survey.collect.service.dto.AppSurveyDetailDto;
import org.dromara.survey.collect.service.dto.SurveyAnswerDto;
import org.dromara.survey.collect.service.dto.SurveyEntryDto;
import org.dromara.survey.survey.service.dto.SurveyTextDto;

import java.util.List;

/**
 * 作答与回收服务（C 端作答 + 管理端回收查询）
 */
public interface IAnswerService {

    /** 入口解析（链接校验 + 状态） */
    SurveyEntryDto entry(String linkNo);

    /** 作答页问卷详情 */
    AppSurveyDetailDto detail(Long surveyId, Integer lang);

    /** 指定语言增量文本 */
    List<SurveyTextDto> texts(Long surveyId, Integer lang);

    /** 提交答卷 */
    AnswerSubmitResultDto submit(Long surveyId, AnswerSubmitDto dto, String clientIp);

    /** 保存草稿 */
    void saveDraft(Long surveyId, String answersJson, String clientIp);

    /** 读取草稿（无则返回 null） */
    AnswerDraftDto getDraft(Long surveyId, String clientIp);

    /** 删除草稿 */
    void deleteDraft(Long surveyId, String clientIp);

    /** 管理端答卷分页 */
    Page<SurveyAnswerDto> page(AnswerQueryDto query, PageQuery pageQuery);

    /** 回收指标 */
    AnswerMetricsDto metrics(Long surveyId);

    /** 标记已处理 */
    void markProcessed(Long answerId);

    /** 管理端答卷详情（按 handler.render 回显，业务键脱敏） */
    AnswerDetailDto answerDetail(Long answerId, boolean rawBizKey);

    /** 原始业务ID（院级管理员，写审计） */
    String rawBizKey(Long answerId);

    /** 导出数据（脱敏、不含 IP） */
    List<AnswerExportDto> exportList(AnswerQueryDto query);

    /** 回收池统计 */
    PoolStatsDto poolStats(Long surveyId);

    /** 我的答卷列表（当前主体） */
    List<SurveyAnswerDto> myAnswers(String clientIp);

    /** 我的答卷详情（受 allow_view_after_submit 控制） */
    AnswerDetailDto myAnswerDetail(Long answerId, String clientIp);
}
