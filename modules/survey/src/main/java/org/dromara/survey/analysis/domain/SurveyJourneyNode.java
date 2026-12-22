package org.dromara.survey.analysis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;

/**
 * survey_journey_node 实体（由 DDL 生成）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_journey_node")
public class SurveyJourneyNode extends SurveyBaseEntity {

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 旅程 id */
    @TableField("journey_id")
    private Long journeyId;
    /** 阶段名称 */
    @TableField("stage_name")
    private String stageName;
    /** 阶段排序 */
    @TableField("stage_order")
    private Integer stageOrder;
    /** 节点名称 */
    @TableField("node_name")
    private String nodeName;
    /** 节点排序 */
    @TableField("node_order")
    private Integer nodeOrder;
    /** 场景描述 */
    @TableField("scene_desc")
    private String sceneDesc;
    /** 痛点 */
    @TableField("pain_point")
    private String painPoint;
    /** 改进机会 */
    private String opportunity;
    /** 用户期望 */
    @TableField("user_expect")
    private String userExpect;
    /** 满意度公式表达式 */
    @TableField("formula_expr")
    private String formulaExpr;
    /** 公式项 JSON */
    @TableField("formula_items")
    private String formulaItems;
    /** 1 启用 0 停用 */
    private Integer enabled;
}
