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
 * survey_import_batch 实体（由 DDL 生成）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_import_batch")
public class SurveyImportBatch extends SurveyBaseEntity {

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 1 国考 2 深圳市考 */
    @TableField("source_type")
    private Integer sourceType;
    /** 1 月度 2 季度 */
    @TableField("period_type")
    private Integer periodType;
    /** 数据期间 */
    @TableField("data_period")
    private String dataPeriod;
    /** 批次号 */
    @TableField("batch_no")
    private String batchNo;
    /** 条目数 */
    @TableField("item_count")
    private Integer itemCount;
    /** 样本量 */
    @TableField("sample_count")
    private Integer sampleCount;
    /** 导入文件名 */
    @TableField("file_name")
    private String fileName;
    /** 0 解析中 1 已导入 2 失败 3 已覆盖 9 删除 */
    private Integer status;
    /** 导入人 id */
    @TableField("imported_by")
    private Long importedBy;
    /** 导入时间 */
    @TableField("import_time")
    private Date importTime;
    /** 备注 */
    private String remarks;
}
