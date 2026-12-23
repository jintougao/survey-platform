package org.dromara.survey.analysis.domain.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.analysis.domain.SurveyJourneyNode;

/**
 * survey_journey_node DTO
 */
@Data
@AutoMapper(target = SurveyJourneyNode.class)
public class SurveyJourneyNodeDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /** 主键ID */
    private Long id;
    /** 旅程 id */
    private Long journeyId;
    /** 阶段名称 */
    private String stageName;
    /** 阶段排序 */
    private Integer stageOrder;
    /** 节点名称 */
    private String nodeName;
    /** 节点排序 */
    private Integer nodeOrder;
    /** 场景描述 */
    private String sceneDesc;
    /** 痛点 */
    private String painPoint;
    /** 改进机会 */
    private String opportunity;
    /** 用户期望 */
    private String userExpect;
    /** 满意度公式表达式 */
    private String formulaExpr;
    /** 公式项 JSON */
    private String formulaItems;
    /** 1 启用 0 停用 */
    private Integer enabled;
}
