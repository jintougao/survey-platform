package org.dromara.survey.survey.event;

import java.util.Date;

/**
 * 问卷版本发布事件（《满意度问卷系统设计》§3.0.6.1）
 * <p>
 * 末级审批通过、生效版本切换完成后在事务内发布；监听方通过
 * {@code @TransactionalEventListener(phase = AFTER_COMMIT)} 在事务提交后消费：
 * ① 写入事件 Outbox（Webhook 推送）；② autoDispatch ∈ {1,2} 时自动创建投放任务。
 * </p>
 *
 * @param surveyId            问卷ID
 * @param versionId           新生效版本ID
 * @param autoDispatch        自动下发策略：0 不自动 1 审批通过后立即 2 定时/条件
 * @param dispatchDefaultHash 默认投放配置（dispatch_default_json）哈希，用于幂等/变更判断
 * @param occurredAt          发布时间（与 version.approved_time 同源）
 */
public record SurveyPublishedEvent(Long surveyId,
                                   Long versionId,
                                   Integer autoDispatch,
                                   String dispatchDefaultHash,
                                   Date occurredAt) {
}
