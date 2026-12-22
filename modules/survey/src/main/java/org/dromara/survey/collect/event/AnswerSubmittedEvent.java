package org.dromara.survey.collect.event;

import java.util.Date;

/**
 * 答卷提交事件（《满意度问卷系统设计》§3.7.5 / §5.3）
 * <p>在提交事务内发布，监听方通过 {@code @TransactionalEventListener(AFTER_COMMIT)}
 * 在事务提交后写入 Outbox，投递 Webhook {@code survey.submit} / {@code sample.reached}。</p>
 *
 * @param surveyId     问卷ID
 * @param versionId    版本ID
 * @param answerId     答卷ID
 * @param submitTime   提交时间
 * @param channelCode  渠道编码
 * @param deliveryId   投放任务ID（可空）
 * @param validFlag    是否有效答卷（1 有效 0 无效）
 * @param sampleReached 本次提交是否使投放任务达到样本目标
 */
public record AnswerSubmittedEvent(Long surveyId,
                                   Long versionId,
                                   Long answerId,
                                   Date submitTime,
                                   String channelCode,
                                   Long deliveryId,
                                   Integer validFlag,
                                   boolean sampleReached) {
}
