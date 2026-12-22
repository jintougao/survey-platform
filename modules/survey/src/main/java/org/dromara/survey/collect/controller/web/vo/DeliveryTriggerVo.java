package org.dromara.survey.collect.controller.web.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Data
public class DeliveryTriggerVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private List<String> channelCodes;
    private Integer targetCount;
    private String contentSummary;
}
