package org.dromara.survey.analysis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;

/**
 * survey_dashboard_component 实体（由 DDL 生成）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_dashboard_component")
public class SurveyDashboardComponent extends SurveyBaseEntity {

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 看板 id */
    @TableField("dashboard_id")
    private Long dashboardId;
    /** 1 图表 2 基础 3 嵌入（占位） */
    @TableField("component_type")
    private Integer componentType;
    /** 组件标题 */
    private String title;
    /** 栅格位置/尺寸/排序 */
    @TableField("layout_json")
    private String layoutJson;
    /** 1 问卷回收数据 2 院内业务数据 3 静态示例数据 */
    @TableField("data_source_type")
    private Integer dataSourceType;
    /** JSON：{dataObject, metric, dimension, timeRange, filters} */
    @TableField("data_binding")
    private String dataBinding;
    /** 排序 */
    @TableField("sort_order")
    private Integer sortOrder;
    /** 0 正常 9 删除 */
    private Integer status;
}
