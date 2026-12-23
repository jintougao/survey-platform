package org.dromara.survey.integration.domain.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Data
public class WebhookTestDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /** 测试工单ID列表 */
    private List<Long> ticketIds;
}
