package org.dromara.survey.collect.domain.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 答卷导出行 DTO（不含 IP；匿名 / 业务键按口径脱敏）
 */
@Data
public class AnswerExportDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /** 答卷ID */
    private Long answerId;
    /** 匿名方式文案（完全匿名/半匿名/可追溯实名） */
    private String anonymityLabel;
    /** 就诊人姓名（匿名答卷脱敏） */
    private String userName;
    /** 就诊科室名称 */
    private String visitDeptName;
    /** 就诊类型文案（门诊/住院等） */
    private String visitTypeLabel;
    /** 作答人满意度得分 */
    private BigDecimal satisfactionScore;
    /** 提交时间 */
    private Date submitTime;
    /** 有效性文案（有效/无效） */
    private String validLabel;
    /** 无效原因 */
    private String invalidReason;
    /** 回收池文案（匿名池/实名池） */
    private String poolLabel;
    /** 投放渠道编码 */
    private String channelCode;
    /** 业务ID（脱敏后） */
    private String bizKeyMasked;
    /** 修订号 */
    private Integer revision;
}
