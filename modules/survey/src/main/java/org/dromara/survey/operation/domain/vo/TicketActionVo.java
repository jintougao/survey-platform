package org.dromara.survey.operation.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.survey.operation.domain.dto.TicketActionDto;

import java.io.Serial;
import java.io.Serializable;

@Data
@AutoMapper(target = TicketActionDto.class)
public class TicketActionVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 处理意见
     */
    private String opinion;
    /**
     * 附件列表（JSON）
     */
    private String attachments;
    /**
     * 整改要求
     */
    private String requirement;
}
