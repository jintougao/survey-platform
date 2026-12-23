package org.dromara.survey.analysis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.analysis.domain.dto.SurveyImportBatchDto;

/**
 * SurveyImportBatch VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyImportBatchDto.class)
public class SurveyImportBatchVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 主键ID
     */
    private Long id;
    /**
     * 1 国考 2 深圳市考
     */
    private Integer sourceType;
    /**
     * 1 月度 2 季度
     */
    private Integer periodType;
    /**
     * 数据期间
     */
    private String dataPeriod;
    /**
     * 批次号
     */
    private String batchNo;
    /**
     * 条目数
     */
    private Integer itemCount;
    /**
     * 样本量
     */
    private Integer sampleCount;
    /**
     * 导入文件名
     */
    private String fileName;
    /**
     * 0 解析中 1 已导入 2 失败 3 已覆盖 9 删除
     */
    private Integer status;
    /**
     * 导入人 id
     */
    private Long importedBy;
    /**
     * 导入时间
     */
    private Date importTime;
    /**
     * 备注
     */
    private String remarks;
}
