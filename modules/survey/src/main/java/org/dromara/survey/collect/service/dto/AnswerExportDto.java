package org.dromara.survey.collect.service.dto;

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
    private Long answerId;
    private String anonymityLabel;
    private String userName;
    private String visitDeptName;
    private String visitTypeLabel;
    private BigDecimal satisfactionScore;
    private Date submitTime;
    private String validLabel;
    private String invalidReason;
    private String poolLabel;
    private String channelCode;
    private String bizKeyMasked;
    private Integer revision;
}
