package org.dromara.survey.notification.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.sse.utils.SseMessageUtils;
import org.dromara.survey.notification.domain.SurveyNotification;
import org.dromara.survey.notification.domain.SurveyTodo;
import org.dromara.survey.notification.mapper.SurveyNotificationMapper;
import org.dromara.survey.notification.mapper.SurveyTodoMapper;
import org.dromara.survey.notification.service.ISurveyNotificationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Date;

/**
 * 站内通知与待办 Service 实现
 */
@RequiredArgsConstructor
@Service
public class SurveyNotificationServiceImpl implements ISurveyNotificationService {

    private final SurveyNotificationMapper notificationMapper;
    private final SurveyTodoMapper todoMapper;

    /**
     * 发送站内通知：落库并推送 SSE（事务提交后发送，避免回滚仍推送）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void sendNotification(Long userId, String userName, int module, String eventType,
                                 Long bizId, Long refId, String title, String content) {
        if (userId == null) {
            return;
        }
        SurveyNotification entity = new SurveyNotification();
        entity.setUserId(userId);
        entity.setUserName(userName);
        entity.setModule(module);
        entity.setEventType(eventType);
        entity.setBizId(bizId);
        entity.setRefId(refId);
        entity.setTitle(title);
        entity.setContent(content);
        entity.setReadFlag(0);
        entity.setCreateTime(new Date());
        notificationMapper.insert(entity);
        pushSseAfterCommit(userId, content);
    }

    /**
     * 创建待办（同一任务同一处理人已存在待处理待办时不重复创建）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createTodo(Long userId, String userName, int module, Long bizId, Long refId,
                           Long approvalId, Long taskId, Integer levelNo, String title, String content) {
        if (userId == null) {
            return;
        }
        if (taskId != null) {
            Long exists = todoMapper.selectCount(Wrappers.<SurveyTodo>lambdaQuery()
                .eq(SurveyTodo::getTaskId, taskId)
                .eq(SurveyTodo::getUserId, userId)
                .eq(SurveyTodo::getStatus, TODO_PENDING));
            if (exists != null && exists > 0) {
                return;
            }
        }
        SurveyTodo entity = new SurveyTodo();
        entity.setUserId(userId);
        entity.setUserName(userName);
        entity.setModule(module);
        entity.setBizId(bizId);
        entity.setRefId(refId);
        entity.setApprovalId(approvalId);
        entity.setTaskId(taskId);
        entity.setLevelNo(levelNo);
        entity.setTitle(title);
        entity.setContent(content);
        entity.setStatus(TODO_PENDING);
        entity.setCreateTime(new Date());
        todoMapper.insert(entity);
    }

    /**
     * 将指定任务下某用户的待处理待办置为指定状态
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void finishTodo(Long taskId, Long userId, int status) {
        if (taskId == null || userId == null) {
            return;
        }
        todoMapper.update(null, Wrappers.<SurveyTodo>lambdaUpdate()
            .eq(SurveyTodo::getTaskId, taskId)
            .eq(SurveyTodo::getUserId, userId)
            .eq(SurveyTodo::getStatus, TODO_PENDING)
            .set(SurveyTodo::getStatus, status)
            .set(SurveyTodo::getHandleTime, new Date()));
    }

    /**
     * 将指定任务下除指定用户外的待处理待办置为已失效
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void invalidateOtherTodos(Long taskId, Long excludeUserId) {
        if (taskId == null) {
            return;
        }
        todoMapper.update(null, Wrappers.<SurveyTodo>lambdaUpdate()
            .eq(SurveyTodo::getTaskId, taskId)
            .eq(SurveyTodo::getStatus, TODO_PENDING)
            .ne(excludeUserId != null, SurveyTodo::getUserId, excludeUserId)
            .set(SurveyTodo::getStatus, TODO_INVALID)
            .set(SurveyTodo::getHandleTime, new Date()));
    }

    /**
     * 将审批实例下全部待处理待办置为指定状态
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void finishTodosByApproval(Long approvalId, int status) {
        if (approvalId == null) {
            return;
        }
        todoMapper.update(null, Wrappers.<SurveyTodo>lambdaUpdate()
            .eq(SurveyTodo::getApprovalId, approvalId)
            .eq(SurveyTodo::getStatus, TODO_PENDING)
            .set(SurveyTodo::getStatus, status)
            .set(SurveyTodo::getHandleTime, new Date()));
    }

    /**
     * 事务提交后向指定用户推送 SSE 消息
     */
    private void pushSseAfterCommit(Long userId, String content) {
        if (userId == null || StringUtils.isBlank(content)) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    SseMessageUtils.sendMessage(userId, content);
                }
            });
        } else {
            SseMessageUtils.sendMessage(userId, content);
        }
    }
}
