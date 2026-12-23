package org.dromara.survey.notification.service;

/**
 * 站内通知与待办 Service
 */
public interface ISurveyNotificationService {

    /** 通知/待办模块：问卷审批 */
    int MODULE_SURVEY_APPROVAL = 1;
    /** 通知/待办模块：工单审批 */
    int MODULE_TICKET_APPROVAL = 2;

    /** 待办状态：待处理 */
    int TODO_PENDING = 0;
    /** 待办状态：已处理 */
    int TODO_HANDLED = 1;
    /** 待办状态：已失效 */
    int TODO_INVALID = 2;

    /**
     * 发送站内通知：落库并推送 SSE
     *
     * @param userId     接收人用户ID
     * @param userName   接收人姓名
     * @param module     通知模块（1问卷审批 2工单审批）
     * @param eventType  触发动作编码
     * @param bizId      业务对象ID（问卷ID/工单ID）
     * @param refId      关联次级ID（版本ID/审批实例ID，可空）
     * @param title      通知标题
     * @param content    通知内容
     */
    void sendNotification(Long userId, String userName, int module, String eventType,
                          Long bizId, Long refId, String title, String content);

    /**
     * 创建待办（落库；同一任务同一处理人已存在待处理待办时不重复创建）
     *
     * @param userId     待办处理人用户ID
     * @param userName   待办处理人姓名
     * @param module     待办模块（1问卷审批 2工单审批）
     * @param bizId      业务对象ID（问卷ID/工单ID）
     * @param refId      关联次级ID（版本ID/工单ID，可空）
     * @param approvalId 审批实例ID（可空）
     * @param taskId     审批任务ID（可空）
     * @param levelNo    审批层级（1科室领导 2院级管理员，可空）
     * @param title      待办标题
     * @param content    待办内容
     */
    void createTodo(Long userId, String userName, int module, Long bizId, Long refId,
                    Long approvalId, Long taskId, Integer levelNo, String title, String content);

    /**
     * 将指定任务下某用户的待处理待办置为指定状态（已处理/已失效）
     */
    void finishTodo(Long taskId, Long userId, int status);

    /**
     * 将指定任务下除指定用户外的待处理待办置为已失效
     */
    void invalidateOtherTodos(Long taskId, Long excludeUserId);

    /**
     * 将审批实例下全部待处理待办置为指定状态（已处理/已失效）
     */
    void finishTodosByApproval(Long approvalId, int status);
}
