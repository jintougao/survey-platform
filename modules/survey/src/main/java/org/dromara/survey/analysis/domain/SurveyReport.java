package org.dromara.survey.analysis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;
import java.util.Date;

/**
 * survey_report 实体（由 DDL 生成）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_report")
public class SurveyReport extends SurveyBaseEntity {

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 报告名称 */
    @TableField("report_name")
    private String reportName;
    /** 1 患者 2 门诊 3 住院 4 职工 5 职能部门 6 医技部门 */
    @TableField("analysis_type")
    private Integer analysisType;
    /** 1 全院 2 科室 */
    @TableField("scope_type")
    private Integer scopeType;
    /** 科室 id（scope_type=2） */
    @TableField("scope_dept_id")
    private Long scopeDeptId;
    /** 科室名称 */
    @TableField("scope_dept_name")
    private String scopeDeptName;
    /** 可选问卷（可空） */
    @TableField("survey_id")
    private Long surveyId;
    /** 1 月报 2 季报 3 年报 */
    @TableField("period_type")
    private Integer periodType;
    /** 2026-11、2026Q4、2026 */
    private String period;
    /** 0 生成中 1 已完成 2 失败 */
    private Integer status;
    /** 1 示例结果（未接模型） 0 真实模型 */
    @TableField("sample_flag")
    private Integer sampleFlag;
    /** 报告内容（结构化 JSON/富文本） */
    private String content;
    /** 1 人工修正过 0 否 */
    @TableField("manual_edited")
    private Integer manualEdited;
    /** PDF 文件（survey_file biz_type=4） */
    @TableField("file_id")
    private Long fileId;
    /** 模型标识 */
    @TableField("model_name")
    private String modelName;
    /** 完成时间 */
    @TableField("finished_time")
    private Date finishedTime;
}
