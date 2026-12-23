package org.dromara.survey.notification.domain.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.survey.notification.domain.SurveyNotification;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 站内通知消息 DTO
 */
@Data
@AutoMapper(target = SurveyNotification.class)
public class SurveyNotificationDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;
    /** 接收人用户ID */
    private Long userId;
    /** 接收人姓名（快照） */
    private String userName;
    /** 通知模块：1问卷审批 2工单审批 */
    private Integer module;
    /** 触发动作编码 */
    private String eventType;
    /** 业务对象ID（问卷ID/工单ID） */
    private Long bizId;
    /** 关联次级ID（版本ID/审批实例ID，可空） */
    private Long refId;
    /** 通知标题 */
    private String title;
    /** 通知内容 */
    private String content;
    /** 阅读状态：0未读 1已读 */
    private Integer readFlag;
    /** 阅读时间 */
    private Date readTime;
    /** 创建时间 */
    private Date createTime;
}
