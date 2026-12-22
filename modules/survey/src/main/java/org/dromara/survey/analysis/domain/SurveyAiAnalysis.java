package org.dromara.survey.analysis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;

/**
 * survey_ai_analysis 实体（由 DDL 生成）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_ai_analysis")
public class SurveyAiAnalysis extends SurveyBaseEntity {

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 分析对象问卷 id（可空=全部问卷） */
    @TableField("survey_id")
    private Long surveyId;
    /** 分析对象版本 id（可空） */
    @TableField("version_id")
    private Long versionId;
    /** 范围：1 全院 2 科室 */
    @TableField("scope_type")
    private Integer scopeType;
    /** 科室 id（scope_type=2） */
    @TableField("dept_id")
    private Long deptId;
    /** 期间类型：1 月 2 季 3 年 */
    @TableField("period_type")
    private Integer periodType;
    /** 期间：2026-11 / 2026Q4 / 2026 */
    private String period;
    /** 0 生成中 1 完成 2 失败 */
    private Integer status;
    /** 1 示例结果（未接模型） 0 真实模型结果 */
    @TableField("sample_flag")
    private Integer sampleFlag;
    /** 情感分布/主题聚类/归因/优先级/代表语句 */
    @TableField("result_json")
    private String resultJson;
    /** 生成的 PDF 报告（survey_file） */
    @TableField("report_file_id")
    private Long reportFileId;
    /** 模型标识 */
    @TableField("model_name")
    private String modelName;
}
