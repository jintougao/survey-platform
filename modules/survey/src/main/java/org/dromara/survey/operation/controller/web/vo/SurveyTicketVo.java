package org.dromara.survey.operation.controller.web.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.operation.service.dto.SurveyTicketDto;

/**
 * SurveyTicket VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyTicketDto.class)
public class SurveyTicketVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private String ticketNo;
    private Integer ticketType;
    private String title;
    private Long respDeptId;
    private String respDeptName;
    private Date dueDate;
    private Integer priority;
    private Integer sourceType;
    private Long sourceRefId;
    private String sourceDesc;
    private String requirement;
    private Integer status;
    private Long processorId;
    private String processorName;
    private Long submitterId;
    private String submitterName;
    private Date closedTime;
    private String issueTag;
    private Integer sourceCount;
    private Long parentTicketId;
    private Integer overdueFlag;
    private Integer escalatedFlag;
    private Date escalateTime;
    private Integer recheckFlag;
    /** 触发规则编码（创建入参，非表字段） */
    private String ruleCode;
    private Integer recheckStatus;
    private Long recheckDeliveryId;
    private Integer recheckResult;
    private String recheckMetricJson;
    private Date recheckTime;
}
