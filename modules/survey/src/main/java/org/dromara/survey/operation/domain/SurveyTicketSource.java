package org.dromara.survey.operation.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * survey_ticket_source 实体（由 DDL 生成）
 */
@Data
@TableName("survey_ticket_source")
public class SurveyTicketSource implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 工单 id */
    @TableField("ticket_id")
    private Long ticketId;
    /** 1 手工 2 旅程 3 AI 文本 4 差评答卷 5 AI 报告 6 复测未达标 7 系统通知 */
    @TableField("source_type")
    private Integer sourceType;
    /** 来源引用（答卷/分析/节点/报告/原工单 id，可空） */
    @TableField("source_ref_id")
    private Long sourceRefId;
    /** 来源问题描述 */
    @TableField("source_desc")
    private String sourceDesc;
    /** 触发规则编码（R01...；手工为空） */
    @TableField("trigger_rule_code")
    private String triggerRuleCode;
    /** 去重键 {rule_code}:{source_type}:{source_ref_id}（唯一，幂等/合并判重；复发工单 R06:6:{原工单id}:{复测delivery_id}） */
    @TableField("dedup_key")
    private String dedupKey;
    /** 0 主来源 1 合并来源 */
    private Integer merged;
    /** 记录时间 */
    @TableField("create_time")
    private Date createTime;
}
