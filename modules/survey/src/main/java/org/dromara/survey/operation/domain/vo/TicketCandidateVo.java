package org.dromara.survey.operation.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.survey.operation.domain.dto.TicketCandidateDto;

import java.io.Serial;
import java.io.Serializable;

@Data
@AutoMapper(target = TicketCandidateDto.class)
public class TicketCandidateVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 工单来源类型：2旅程分析 3AI文本分析 4差评答卷 5AI智能报告 6复测未达标
     */
    private Integer sourceType;
    /**
     * 来源记录ID（答卷/报告/分析/节点/原工单ID）
     */
    private Long sourceRefId;
    /**
     * 来源问题描述
     */
    private String sourceDesc;
    /**
     * 触发原因文案
     */
    private String reasonLabel;
    /**
     * 关联问卷ID
     */
    private Long surveyId;
    /**
     * 建议责任科室ID
     */
    private Long deptId;
    /**
     * 建议责任科室名称
     */
    private String deptName;
    /**
     * 触发规则编码
     */
    private String ruleCode;
}
