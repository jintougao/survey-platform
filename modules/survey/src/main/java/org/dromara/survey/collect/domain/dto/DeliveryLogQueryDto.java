package org.dromara.survey.collect.domain.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 触达日志查询 DTO
 */
@Data
public class DeliveryLogQueryDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /** 投放任务ID */
    private Long deliveryId;
    /** 渠道编码（SMS/WECOM/OA_TODO/WECHAT_MP/ALIPAY/IN_APP...） */
    private String channelCode;
    /** 动作：TODO / SMS / PUSH / TRIGGER / REMIND */
    private String action;
    /** 批次号（幂等） */
    private String batchNo;
}
