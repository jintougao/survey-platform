package org.dromara.survey.integration.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.integration.domain.dto.SurveyEventRuleDto;

/**
 * SurveyEventRule VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyEventRuleDto.class)
public class SurveyEventRuleVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 主键ID
     */
    private Long id;
    /**
     * 规则名称
     */
    private String ruleName;
    /**
     * 事件编码（如 VISIT_END / DISCHARGE_SETTLE）
     */
    private String eventCode;
    /**
     * 来源系统
     */
    private String sourceSystem;
    /**
     * 1 发起问卷 2 创建工单 3 推送 OA 闭环通知...
     */
    private Integer actionType;
    /**
     * 目标 id（问卷/投放/模板）
     */
    private Long targetId;
    /**
     * 条件 JSON（原文档字段名 condition；condition 为 MySQL 保留字故改名）
     */
    private String conditionJson;
    /**
     * 1 启用 0 停用
     */
    private Integer enabled;
}
