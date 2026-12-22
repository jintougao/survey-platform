package org.dromara.survey.analysis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;

/**
 * survey_metric 实体（由 DDL 生成）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_metric")
public class SurveyMetric extends SurveyBaseEntity {

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 指标编码（唯一，如 PATIENT_SATISFACTION_OP） */
    @TableField("metric_code")
    private String metricCode;
    /** 指标名称（如"门诊综合口径"） */
    @TableField("metric_name")
    private String metricName;
    /** 1 满意度 2 回收量 3 有效率 4 整改办结 5 NPS（二期） 6 自定义 */
    @TableField("metric_type")
    private Integer metricType;
    /** 1 患者 2 职工 3 通用 */
    @TableField("subject_scope")
    private Integer subjectScope;
    /** 1 月 2 季 3 年 0 不限 */
    @TableField("period_type")
    private Integer periodType;
    /** 适用问卷（JSON 数组；空=全部） */
    @TableField("survey_ids")
    private String surveyIds;
    /** 口径版本号（同一 metric_code 递增） */
    @TableField("version_no")
    private Integer versionNo;
    /** 公式表达式（+ - * / ( ) 与 [题目id]） */
    @TableField("formula_expr")
    private String formulaExpr;
    /** JSON：{items:[{questionId,surveyId,versionId,weight,normalize}]} */
    @TableField("formula_items")
    private String formulaItems;
    /** 0 草稿 1 生效 2 停用 9 删除（同 code 至多 1 个生效） */
    private Integer status;
}
