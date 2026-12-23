package org.dromara.survey.collect.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Data
public class DeliveryTriggerVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 渠道编码列表
     */
    private List<String> channelCodes;
    /**
     * 目标发放人数
     */
    private Integer targetCount;
    /**
     * 发放内容摘要
     */
    private String contentSummary;
}
