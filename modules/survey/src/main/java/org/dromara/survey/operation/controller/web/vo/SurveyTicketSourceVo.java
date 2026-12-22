package org.dromara.survey.operation.controller.web.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.operation.service.dto.SurveyTicketSourceDto;

/**
 * SurveyTicketSource VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyTicketSourceDto.class)
public class SurveyTicketSourceVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private Long ticketId;
    private Integer sourceType;
    private Long sourceRefId;
    private String sourceDesc;
    private String triggerRuleCode;
    private String dedupKey;
    private Integer merged;
    private Date createTime;
}
