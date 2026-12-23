package org.dromara.survey.collect.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

@Data
public class AnswerVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 答卷ID
     */
    private Long id;
    /**
     * 问卷ID
     */
    private Long surveyId;
    /**
     * 问卷版本ID
     */
    private Long versionId;
    /**
     * 版本号
     */
    private Integer versionNo;
    /**
     * 作答人姓名（匿名答卷脱敏或为空）
     */
    private String userName;
    /**
     * 作答人所属科室名称
     */
    private String deptName;
    /**
     * 匿名方式：1完全匿名 2半匿名 3可追溯实名
     */
    private Integer anonymityLevel;
    /**
     * 回收池：1匿名池 2实名池
     */
    private Integer pool;
    /**
     * 回收池中文文案
     */
    private String poolLabel;
    /**
     * 1正常 2作废
     */
    private Integer status;
    /**
     * 有效性：1有效 0无效
     */
    private Integer validFlag;
    /**
     * 无效原因
     */
    private String invalidReason;
    /**
     * 修订号
     */
    private Integer revision;
    /**
     * 评分题数量
     */
    private Integer ratingCount;
    /**
     * 作答人得分
     */
    private BigDecimal userScore;
    /**
     * 满分
     */
    private BigDecimal fullScore;
    /**
     * 得分率（userScore/fullScore）
     */
    private BigDecimal scoreRate;
    /**
     * 作答人满意度得分
     */
    private BigDecimal satisfactionScore;
    /**
     * 就诊科室ID
     */
    private Long visitDeptId;
    /**
     * 就诊科室名称
     */
    private String visitDeptName;
    /**
     * 就诊类型：1门诊 2住院
     */
    private Integer visitType;
    /**
     * 投放渠道编码
     */
    private String channelCode;
    /**
     * 提交时间
     */
    private Date submitTime;
    /**
     * 作答时长（秒）
     */
    private Integer durationSeconds;
    /**
     * 是否已处理：1是 0否
     */
    private Integer processFlag;
}
