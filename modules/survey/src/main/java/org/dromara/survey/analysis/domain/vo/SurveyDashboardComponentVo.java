package org.dromara.survey.analysis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.analysis.domain.dto.SurveyDashboardComponentDto;

/**
 * SurveyDashboardComponent VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyDashboardComponentDto.class)
public class SurveyDashboardComponentVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 主键ID
     */
    private Long id;
    /**
     * 看板 id
     */
    private Long dashboardId;
    /**
     * 1 图表 2 基础 3 嵌入（占位）
     */
    private Integer componentType;
    /**
     * 组件标题
     */
    private String title;
    /**
     * 栅格位置/尺寸/排序
     */
    private String layoutJson;
    /**
     * 1 问卷回收数据 2 院内业务数据 3 静态示例数据
     */
    private Integer dataSourceType;
    /**
     * JSON：{dataObject, metric, dimension, timeRange, filters}
     */
    private String dataBinding;
    /**
     * 排序
     */
    private Integer sortOrder;
    /**
     * 0 正常 9 删除
     */
    private Integer status;
}
