package org.dromara.survey.collect.controller.app.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

@Data
public class AnswerVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private Long surveyId;
    private Long versionId;
    private Integer versionNo;
    private String userName;
    private String deptName;
    private Integer anonymityLevel;
    private Integer pool;
    private String poolLabel;
    private Integer status;
    private Integer validFlag;
    private String invalidReason;
    private Integer revision;
    private Integer ratingCount;
    private BigDecimal userScore;
    private BigDecimal fullScore;
    private BigDecimal scoreRate;
    private BigDecimal satisfactionScore;
    private Long visitDeptId;
    private String visitDeptName;
    private Integer visitType;
    private String channelCode;
    private Date submitTime;
    private Integer durationSeconds;
    private Integer processFlag;
}
