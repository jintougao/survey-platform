package org.dromara.survey.collect.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 答卷头表 survey_answer
 */
@Data
@TableName("survey_answer")
public class SurveyAnswer implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId("id")
    private Long id;
    private Long surveyId;
    private Long versionId;
    private Integer versionNo;
    private Long userId;
    private String userName;
    private Long deptId;
    private String deptName;
    private Long visitDeptId;
    private String visitDeptName;
    private Integer visitType;
    private String anonKey;
    private String bizKey;
    private String bizSerial;
    private String batchNo;
    private Integer revision;
    /** 1正常 2作废 */
    private Integer status;
    private Date submitTime;
    private Integer durationSeconds;
    private Integer ratingCount;
    private BigDecimal userScore;
    private BigDecimal fullScore;
    private BigDecimal scoreRate;
    private BigDecimal satisfactionScore;
    private String logicPathJson;
    private String clientIp;
    private Date createTime;
    private Integer enable;
    private Long deliveryId;
    private String channelCode;
    private Integer anonymityLevel;
    private Integer pool;
    private Integer validFlag;
    private String invalidReason;
    private String deviceHash;
    private Integer processFlag;
    private Long processorId;
    private Date processTime;
    private Integer submitLang;
    /** 唯一键（limit_scope 维度 + 主体；one_response=0 时为空） */
    private String uniqueKey;
}
