package org.dromara.survey.analysis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.analysis.domain.dto.SurveyReportDto;

/**
 * SurveyReport VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyReportDto.class)
public class SurveyReportVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 主键ID
     */
    private Long id;
    /**
     * 报告名称
     */
    private String reportName;
    /**
     * 1 患者 2 门诊 3 住院 4 职工 5 职能部门 6 医技部门
     */
    private Integer analysisType;
    /**
     * 1 全院 2 科室
     */
    private Integer scopeType;
    /**
     * 科室 id（scope_type=2）
     */
    private Long scopeDeptId;
    /**
     * 科室名称
     */
    private String scopeDeptName;
    /**
     * 可选问卷（可空）
     */
    private Long surveyId;
    /**
     * 1 月报 2 季报 3 年报
     */
    private Integer periodType;
    /**
     * 2026-11、2026Q4、2026
     */
    private String period;
    /**
     * 0 生成中 1 已完成 2 失败
     */
    private Integer status;
    /**
     * 1 示例结果（未接模型） 0 真实模型
     */
    private Integer sampleFlag;
    /**
     * 报告内容（结构化 JSON/富文本）
     */
    private String content;
    /**
     * 1 人工修正过 0 否
     */
    private Integer manualEdited;
    /**
     * PDF 文件（survey_file biz_type=4）
     */
    private Long fileId;
    /**
     * 模型标识
     */
    private String modelName;
    /**
     * 完成时间
     */
    private Date finishedTime;
}
