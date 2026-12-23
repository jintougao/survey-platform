package org.dromara.survey.collect.domain.vo;

import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 答卷导出 VO（不含 IP；匿名与业务键按口径脱敏）
 */
@Data
@ExcelIgnoreUnannotated
public class AnswerExportVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 答卷ID
     */
    @ExcelProperty(value = "答卷编号")
    private Long answerId;
    /**
     * 匿名方式文案（完全匿名/半匿名/可追溯实名）
     */
    @ExcelProperty(value = "匿名方式")
    private String anonymityLabel;
    /**
     * 就诊人姓名（匿名答卷脱敏）
     */
    @ExcelProperty(value = "就诊人")
    private String userName;
    /**
     * 就诊科室名称
     */
    @ExcelProperty(value = "就诊科室")
    private String visitDeptName;
    /**
     * 就诊类型文案（门诊/住院等）
     */
    @ExcelProperty(value = "就诊类型")
    private String visitTypeLabel;
    /**
     * 作答人满意度得分
     */
    @ExcelProperty(value = "满意度")
    private BigDecimal satisfactionScore;
    /**
     * 提交时间
     */
    @ExcelProperty(value = "提交时间")
    private Date submitTime;
    /**
     * 有效性文案（有效/无效）
     */
    @ExcelProperty(value = "有效性")
    private String validLabel;
    /**
     * 无效原因
     */
    @ExcelProperty(value = "无效原因")
    private String invalidReason;
    /**
     * 回收池文案（匿名池/实名池）
     */
    @ExcelProperty(value = "回收池")
    private String poolLabel;
    /**
     * 投放渠道编码
     */
    @ExcelProperty(value = "渠道")
    private String channelCode;
    /**
     * 业务ID（脱敏后）
     */
    @ExcelProperty(value = "业务ID")
    private String bizKeyMasked;
    /**
     * 修订号
     */
    @ExcelProperty(value = "修订号")
    private Integer revision;
}
