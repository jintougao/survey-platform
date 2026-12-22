package org.dromara.survey.analysis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;
import java.math.BigDecimal;

/**
 * survey_import_item 实体（由 DDL 生成）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_import_item")
public class SurveyImportItem extends SurveyBaseEntity {

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 导入批次 id */
    @TableField("batch_id")
    private Long batchId;
    /** 题目序号 */
    @TableField("question_no")
    private Integer questionNo;
    /** 题目标题 */
    @TableField("question_title")
    private String questionTitle;
    /** 样本量 */
    @TableField("sample_count")
    private Integer sampleCount;
    /** 满意率 */
    @TableField("satisfy_rate")
    private BigDecimal satisfyRate;
    /** 不满意率 */
    @TableField("dissatisfy_rate")
    private BigDecimal dissatisfyRate;
}
