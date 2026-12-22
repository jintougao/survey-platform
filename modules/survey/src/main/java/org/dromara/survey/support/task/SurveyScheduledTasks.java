package org.dromara.survey.support.task;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.survey.collect.domain.SurveyAnswerDraft;
import org.dromara.survey.collect.domain.SurveyDefenseLog;
import org.dromara.survey.collect.mapper.SurveyAnswerDraftMapper;
import org.dromara.survey.collect.mapper.SurveyDefenseLogMapper;
import org.dromara.survey.integration.service.IIntegrationService;
import org.dromara.survey.support.service.IFileService;
import org.dromara.survey.survey.domain.SurveyApprovalTask;
import org.dromara.survey.survey.mapper.SurveyApprovalTaskMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;

/**
 * 定时任务：草稿清理 / 临时附件清理 / 防御日志归档 / 审批超时提醒 / 事件 Outbox 投递
 */
@Component
@RequiredArgsConstructor
public class SurveyScheduledTasks {

    private static final Logger log = LoggerFactory.getLogger(SurveyScheduledTasks.class);

    private final SurveyAnswerDraftMapper draftMapper;
    private final SurveyDefenseLogMapper defenseLogMapper;
    private final SurveyApprovalTaskMapper approvalTaskMapper;
    private final IFileService fileService;
    private final IIntegrationService integrationService;

    /** 每小时清理过期草稿 */
    @Scheduled(fixedDelay = 3_600_000L, initialDelay = 60_000L)
    public void cleanExpiredDrafts() {
        try {
            int deleted = draftMapper.delete(Wrappers.<SurveyAnswerDraft>lambdaQuery()
                .lt(SurveyAnswerDraft::getExpireTime, new Date()));
            if (deleted > 0) {
                log.info("清理过期作答草稿 {} 条", deleted);
            }
        } catch (Exception e) {
            log.warn("清理过期草稿失败: {}", e.getMessage());
        }
    }

    /** 每日清理 24 小时前未绑定临时附件 */
    @Scheduled(fixedDelay = 86_400_000L, initialDelay = 120_000L)
    public void cleanTempFiles() {
        try {
            int clean = fileService.cleanTempFiles(24);
            if (clean > 0) {
                log.info("清理临时附件 {} 个", clean);
            }
        } catch (Exception e) {
            log.warn("清理临时附件失败: {}", e.getMessage());
        }
    }

    /** 每日清理 90 天前防御日志 */
    @Scheduled(fixedDelay = 86_400_000L, initialDelay = 180_000L)
    public void cleanDefenseLogs() {
        try {
            Date threshold = new Date(System.currentTimeMillis() - 90L * 86_400_000L);
            int deleted = defenseLogMapper.delete(Wrappers.<SurveyDefenseLog>lambdaQuery()
                .lt(SurveyDefenseLog::getCreateTime, threshold));
            if (deleted > 0) {
                log.info("清理防御日志 {} 条", deleted);
            }
        } catch (Exception e) {
            log.warn("清理防御日志失败: {}", e.getMessage());
        }
    }

    /** 每 10 分钟扫描超时未处理审批任务（记录告警日志，供运维/站内提醒接入） */
    @Scheduled(fixedDelay = 600_000L, initialDelay = 240_000L)
    public void remindApprovalTimeout() {
        try {
            Date threshold = new Date(System.currentTimeMillis() - 24L * 3_600_000L);
            List<SurveyApprovalTask> timeoutTasks = approvalTaskMapper.selectList(
                Wrappers.<SurveyApprovalTask>lambdaQuery()
                    .eq(SurveyApprovalTask::getStatus, 0)
                    .lt(SurveyApprovalTask::getCreateTime, threshold)
                    .last("limit 100"));
            if (!timeoutTasks.isEmpty()) {
                log.warn("发现 {} 个审批任务超过 24 小时未处理，需提醒审批人", timeoutTasks.size());
            }
        } catch (Exception e) {
            log.warn("审批超时扫描失败: {}", e.getMessage());
        }
    }

    /** 每 60 秒投递事件 Outbox（Webhook 推送 + 重试） */
    @Scheduled(fixedDelay = 60_000L, initialDelay = 60_000L)
    public void dispatchOutbox() {
        try {
            int sent = integrationService.dispatchOutbox();
            if (sent > 0) {
                log.info("事件 Outbox 投递 {} 条", sent);
            }
        } catch (Exception e) {
            log.warn("事件 Outbox 投递失败: {}", e.getMessage());
        }
    }
}
