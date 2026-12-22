package org.dromara.survey.collect.service.dto;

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
    private Long deliveryId;
    private String channelCode;
    private String action;
    private String batchNo;
}
