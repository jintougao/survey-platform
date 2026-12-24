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
        // 组装未读通知记录并落库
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
        // 注册事务提交后 SSE 推送，避免事务回滚仍推送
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
            // 同一任务同一处理人已有待处理待办：幂等跳过，避免重复创建
            Long exists = todoMapper.selectCount(Wrappers.<SurveyTodo>lambdaQuery()
                .eq(SurveyTodo::getTaskId, taskId)
                .eq(SurveyTodo::getUserId, userId)
                .eq(SurveyTodo::getStatus, TODO_PENDING));
            if (exists != null && exists > 0) {
                return;
            }
        }
        // 新建待处理状态的站内待办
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
        // 仅将待处理（TODO_PENDING）的匹配待办更新为目标状态并记录处理时间
        todoMapper.update(null, Wrappers.<SurveyTodo>lambdaUpdate()
            .eq(SurveyTodo::getTaskId, taskId)
            .eq(SurveyTodo::getUserId, userId)
            .eq(SurveyTodo::getStatus, TODO_PENDING)
            .set(SurveyTodo::getStatus, status)
            .set(SurveyTodo::getHandleTime, new Date()));
    }

    /**
     * 将指定版本下全部待处理待办置为指定状态（任一节点审批结束/流转时清理同版本各审批人的待办）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void finishTodosByVersion(Long versionId, int status) {
        if (versionId == null) {
            return;
        }
        // 仅清理问卷审批模块下该版本的全部待处理待办
        todoMapper.update(null, Wrappers.<SurveyTodo>lambdaUpdate()
            .eq(SurveyTodo::getModule, MODULE_SURVEY_APPROVAL)
            .eq(SurveyTodo::getRefId, versionId)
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
        // 存在事务同步时注册 afterCommit 回调，事务提交后才发送 SSE
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    SseMessageUtils.sendMessage(userId, content);
                }
            });
        } else {
            // 无事务上下文时直接发送
            SseMessageUtils.sendMessage(userId, content);
        }
    }
}
