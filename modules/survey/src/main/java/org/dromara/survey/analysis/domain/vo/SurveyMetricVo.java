package org.dromara.survey.analysis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.analysis.domain.dto.SurveyMetricDto;

/**
 * SurveyMetric VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyMetricDto.class)
public class SurveyMetricVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 主键ID
     */
    private Long id;
    /**
     * 指标编码（唯一，如 PATIENT_SATISFACTION_OP）
     */
    private String metricCode;
    /**
     * 指标名称（如"门诊综合口径"）
     */
    private String metricName;
    /**
     * 1 满意度 2 回收量 3 有效率 4 整改办结 5 NPS（二期） 6 自定义
     */
    private Integer metricType;
    /**
     * 1 患者 2 职工 3 通用
     */
    private Integer subjectScope;
    /**
     * 1 月 2 季 3 年 0 不限
     */
    private Integer periodType;
    /**
     * 适用问卷（JSON 数组；空=全部）
     */
    private String surveyIds;
    /**
     * 口径版本号（同一 metric_code 递增）
     */
    private Integer versionNo;
    /**
     * 公式表达式（+ - * / ( ) 与 [题目id]）
     */
    private String formulaExpr;
    /**
     * JSON：{items:[{questionId,surveyId,versionId,weight,normalize}]}
     */
    private String formulaItems;
    /**
     * 0 草稿 1 生效 2 停用 9 删除（同 code 至多 1 个生效）
     */
    private Integer status;
}
