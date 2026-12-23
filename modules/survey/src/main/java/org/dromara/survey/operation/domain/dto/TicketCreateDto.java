package org.dromara.survey.operation.domain.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 工单创建 DTO
 */
@Data
public class TicketCreateDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /** 1 整改工单 2 通知工单 */
    private Integer ticketType;
    /** 工单标题 */
    private String title;
    /** 责任科室 id */
    private Long respDeptId;
    /** 责任科室名称 */
    private String respDeptName;
    /** 整改期限（SLA） */
    private Date dueDate;
    /** 1 一般 2 紧急 */
    private Integer priority;
    /** 1 手工创建 2 旅程分析 3 AI 文本分析 4 差评答卷 5 AI 智能报告 6 复测未达标（复发工单） 7 系统通知（可选）；主来源，全量来源见 survey_ticket_source */
    private Integer sourceType;
    /** 来源引用（答卷/报告/分析/节点/原工单 id，可空） */
    private Long sourceRefId;
    /** 来源问题描述 */
    private String sourceDesc;
    /** 处理要求（整改要求与验收标准） */
    private String requirement;
    /** 问题标签（合并判定/统计维度，来自触发规则/主题/手工） */
    private String issueTag;
    /** 触发规则编码（如 R01 差评答卷，用于去重幂等） */
    private String ruleCode;
    /** 处理人 id（默认责任科室接口人） */
    private Long processorId;
    /** 处理人姓名 */
    private String processorName;
    /** 是否需复测：0 否 1 是 */
    private Integer recheckFlag;
    /** 幂等请求键（Idempotency-Key 头，手工建单无 ruleCode 时组成 MANUAL:{key} 去重键） */
    private String idempotencyKey;
}
