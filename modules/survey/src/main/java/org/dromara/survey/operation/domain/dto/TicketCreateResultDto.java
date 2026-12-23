package org.dromara.survey.operation.domain.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 工单创建结果 DTO（§3.0.4 C 幂等语义）
 * <p>首次建单 existing=false；命中已有 dedup_key 工单 existing=true，已闭环时 closed=true。</p>
 */
@Data
public class TicketCreateResultDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /** 工单ID */
    private Long ticketId;
    /** 是否命中已有工单（true 表示复用/合并） */
    private Boolean existing;
    /** 是否已闭环 */
    private Boolean closed;
}
