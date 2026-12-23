package org.dromara.survey.collect.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.collect.domain.dto.SurveyDeliveryLogDto;

/**
 * SurveyDeliveryLog VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyDeliveryLogDto.class)
public class SurveyDeliveryLogVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 主键ID
     */
    private Long id;
    /**
     * 关联投放任务（可空）
     */
    private Long deliveryId;
    /**
     * 关联触发规则（可空）
     */
    private Long ruleId;
    /**
     * 批次号（幂等）
     */
    private String batchNo;
    /**
     * 渠道：SMS/WECOM/OA_TODO/WECHAT_MP/ALIPAY/IN_APP...
     */
    private String channelCode;
    /**
     * TODO / SMS / PUSH / TRIGGER / REMIND
     */
    private String action;
    /**
     * 目标数
     */
    private Integer targetCount;
    /**
     * 成功数
     */
    private Integer successCount;
    /**
     * 失败数
     */
    private Integer failCount;
    /**
     * 0 处理中 1 成功 2 部分失败 3 失败
     */
    private Integer status;
    /**
     * 内容摘要（短信内容脱敏摘要）
     */
    private String contentSummary;
    /**
     * 触达去重键（规则+主体+渠道）
     */
    private String dedupKey;
    /**
     * 下发人 id
     */
    private Long operatorId;
    /**
     * 下发人姓名
     */
    private String operatorName;
    /**
     * 开始时间
     */
    private Date startTime;
    /**
     * 结束时间
     */
    private Date endTime;
    /**
     * 失败摘要
     */
    private String errorMsg;
    /**
     * 记录时间
     */
    private Date createTime;
}
