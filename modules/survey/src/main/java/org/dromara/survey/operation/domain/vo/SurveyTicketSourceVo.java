package org.dromara.survey.operation.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.operation.domain.dto.SurveyTicketSourceDto;

/**
 * SurveyTicketSource VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyTicketSourceDto.class)
public class SurveyTicketSourceVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 主键ID
     */
    private Long id;
    /**
     * 工单 id
     */
    private Long ticketId;
    /**
     * 1 手工 2 旅程 3 AI 文本 4 差评答卷 5 AI 报告 6 复测未达标 7 系统通知
     */
    private Integer sourceType;
    /**
     * 来源引用（答卷/分析/节点/报告/原工单 id，可空）
     */
    private Long sourceRefId;
    /**
     * 来源问题描述
     */
    private String sourceDesc;
    /**
     * 触发规则编码（R01...；手工为空）
     */
    private String triggerRuleCode;
    /**
     * 去重键 {rule_code}:{source_type}:{source_ref_id}（唯一，幂等/合并判重；复发工单 R06:6:{原工单id}:{复测delivery_id}）
     */
    private String dedupKey;
    /**
     * 0 主来源 1 合并来源
     */
    private Integer merged;
    /**
     * 记录时间
     */
    private Date createTime;
}
