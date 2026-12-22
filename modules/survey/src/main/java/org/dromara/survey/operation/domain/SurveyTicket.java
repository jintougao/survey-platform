package org.dromara.survey.operation.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;
import java.util.Date;

/**
 * survey_ticket 实体（由 DDL 生成）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_ticket")
public class SurveyTicket extends SurveyBaseEntity {

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 工单号（唯一，业务编号） */
    @TableField("ticket_no")
    private String ticketNo;
    /** 1 整改工单 2 通知工单 */
    @TableField("ticket_type")
    private Integer ticketType;
    /** 工单标题 */
    private String title;
    /** 责任科室 id */
    @TableField("resp_dept_id")
    private Long respDeptId;
    /** 责任科室名称 */
    @TableField("resp_dept_name")
    private String respDeptName;
    /** 整改期限（SLA） */
    @TableField("due_date")
    private Date dueDate;
    /** 1 一般 2 紧急 */
    private Integer priority;
    /** 1 手工创建 2 旅程分析 3 AI 文本分析 4 差评答卷 5 AI 智能报告 6 复测未达标（复发工单） 7 系统通知（可选）；主来源，全量来源见 survey_ticket_source */
    @TableField("source_type")
    private Integer sourceType;
    /** 来源引用（答卷/报告/分析/节点/原工单 id，可空） */
    @TableField("source_ref_id")
    private Long sourceRefId;
    /** 来源问题描述 */
    @TableField("source_desc")
    private String sourceDesc;
    /** 处理要求（整改要求与验收标准） */
    private String requirement;
    /** 0 初始 1 整改中 2 闭环审批中 3 退回 4 已闭环 9 作废 */
    private Integer status;
    /** 处理人 id（默认责任科室接口人） */
    @TableField("processor_id")
    private Long processorId;
    /** 处理人姓名 */
    @TableField("processor_name")
    private String processorName;
    /** 创建/下发人 id */
    @TableField("submitter_id")
    private Long submitterId;
    /** 创建/下发人姓名 */
    @TableField("submitter_name")
    private String submitterName;
    /** 闭环时间 */
    @TableField("closed_time")
    private Date closedTime;
    /** 问题标签（合并判定/统计维度，来自触发规则/主题/手工） */
    @TableField("issue_tag")
    private String issueTag;
    /** 来源数量（主来源 1 + 合并来源数，与 survey_ticket_source 行数一致） */
    @TableField("source_count")
    private Integer sourceCount;
    /** 复发工单关联的原工单 id（复测未达标/复发） */
    @TableField("parent_ticket_id")
    private Long parentTicketId;
    /** 超期标记：1 未闭环且 now > due_date */
    @TableField("overdue_flag")
    private Integer overdueFlag;
    /** 超期已升级院级管理员 */
    @TableField("escalated_flag")
    private Integer escalatedFlag;
    /** 升级时间 */
    @TableField("escalate_time")
    private Date escalateTime;
    /** 是否需复测：0 否 1 是 */
    @TableField("recheck_flag")
    private Integer recheckFlag;
    /** 0 无需/未发起 1 待复测 2 已复测 */
    @TableField("recheck_status")
    private Integer recheckStatus;
    /** 复测投放任务 id（survey_delivery.biz_type=2） */
    @TableField("recheck_delivery_id")
    private Long recheckDeliveryId;
    /** 1 达标 2 未达标 */
    @TableField("recheck_result")
    private Integer recheckResult;
    /** 复测对比指标（整改前/后期间、指标值、样本） */
    @TableField("recheck_metric_json")
    private String recheckMetricJson;
    /** 复测完成时间 */
    @TableField("recheck_time")
    private Date recheckTime;
}
