package org.dromara.survey.operation.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.survey.operation.domain.dto.TicketCreateResultDto;

import java.io.Serial;
import java.io.Serializable;

/**
 * 工单创建结果 VO（出参：{ticketId, existing, closed}）
 */
@Data
@AutoMapper(target = TicketCreateResultDto.class)
public class TicketCreateResultVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 工单ID
     */
    private Long ticketId;
    /**
     * 是否命中已有工单（true 表示复用/合并）
     */
    private Boolean existing;
    /**
     * 是否已闭环
     */
    private Boolean closed;
}
