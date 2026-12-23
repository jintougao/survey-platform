package org.dromara.survey.notification.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 站内通知消息表 survey_notification
 */
@Data
@TableName("survey_notification")
public class SurveyNotification implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId("id")
    private Long id;

    /** 接收人用户ID */
    private Long userId;

    /** 接收人姓名（快照） */
    private String userName;

    /** 通知模块：1问卷审批 2工单审批 */
    private Integer module;

    /** 触发动作编码：SUBMIT_APPROVER/L1_PASS_SUBMITTER/L1_PASS_OTHER/L1_PASS_NEXT/L1_REJECT_SUBMITTER/L1_REJECT_OTHER/L2_PASS_SUBMITTER/L2_PASS_OTHER/L2_REJECT_SUBMITTER/L2_REJECT_OTHER */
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
