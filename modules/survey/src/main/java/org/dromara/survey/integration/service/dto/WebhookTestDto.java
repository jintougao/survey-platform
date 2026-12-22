package org.dromara.survey.integration.service.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Data
public class WebhookTestDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private List<Long> ticketIds;
}
