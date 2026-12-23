package org.dromara.survey.notification.domain.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.survey.notification.domain.SurveyTodo;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 用户待办 DTO
 */
@Data
@AutoMapper(target = SurveyTodo.class)
public class SurveyTodoDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;
    /** 待办处理人用户ID */
    private Long userId;
    /** 待办处理人姓名（快照） */
    private String userName;
    /** 待办模块：1问卷审批 2工单审批 */
    private Integer module;
    /** 业务对象ID（问卷ID/工单ID） */
    private Long bizId;
    /** 关联次级ID（版本ID/工单ID，可空） */
    private Long refId;
    /** 审批实例ID */
    private Long approvalId;
    /** 审批任务ID */
    private Long taskId;
    /** 审批层级：1科室领导 2院级管理员 */
    private Integer levelNo;
    /** 待办标题 */
    private String title;
    /** 待办内容 */
    private String content;
    /** 状态：0待处理 1已处理 2已失效 */
    private Integer status;
    /** 处理/失效时间 */
    private Date handleTime;
    /** 创建时间 */
    private Date createTime;
}
