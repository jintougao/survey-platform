package org.dromara.survey.collect.controller.web.vo;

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
    @ExcelProperty(value = "答卷编号")
    private Long answerId;
    @ExcelProperty(value = "匿名方式")
    private String anonymityLabel;
    @ExcelProperty(value = "就诊人")
    private String userName;
    @ExcelProperty(value = "就诊科室")
    private String visitDeptName;
    @ExcelProperty(value = "就诊类型")
    private String visitTypeLabel;
    @ExcelProperty(value = "满意度")
    private BigDecimal satisfactionScore;
    @ExcelProperty(value = "提交时间")
    private Date submitTime;
    @ExcelProperty(value = "有效性")
    private String validLabel;
    @ExcelProperty(value = "无效原因")
    private String invalidReason;
    @ExcelProperty(value = "回收池")
    private String poolLabel;
    @ExcelProperty(value = "渠道")
    private String channelCode;
    @ExcelProperty(value = "业务ID")
    private String bizKeyMasked;
    @ExcelProperty(value = "修订号")
    private Integer revision;
}
