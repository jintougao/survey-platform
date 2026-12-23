package org.dromara.survey.collect.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 答卷列表查询入参 VO
 */
@Data
public class AnswerPageReqVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 问卷ID
     */
    private Long surveyId;
    /**
     * 有效性筛选：1有效 0无效
     */
    private Integer validFlag;
    /**
     * 回收池筛选：1匿名池 2实名池
     */
    private Integer pool;
    /**
     * 匿名方式筛选：1完全匿名 2半匿名 3可追溯实名
     */
    private Integer anonymityLevel;
    /**
     * 投放渠道编码
     */
    private String channelCode;
    /**
     * 就诊类型筛选（1门诊 2住院）
     */
    private Integer visitType;
    /**
     * 就诊科室ID
     */
    private Long visitDeptId;
}
