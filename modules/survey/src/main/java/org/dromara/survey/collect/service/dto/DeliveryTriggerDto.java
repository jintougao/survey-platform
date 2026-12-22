package org.dromara.survey.collect.service.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 手动下发 DTO
 */
@Data
public class DeliveryTriggerDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private List<String> channelCodes;
    private Integer targetCount;
    private String contentSummary;
}
