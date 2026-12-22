package org.dromara.survey.collect.controller.web.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.collect.service.dto.SurveyDeliveryDto;

/**
 * SurveyDelivery VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyDeliveryDto.class)
public class SurveyDeliveryVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private Long surveyId;
    private Long versionId;
    private String taskName;
    private Integer targetType;
    private String targetScope;
    private String channelCodes;
    private Integer periodType;
    private Integer cycleType;
    private Date startTime;
    private Date endTime;
    private Integer sampleTarget;
    private Integer sampleMax;
    private Integer sampleMin;
    private Integer anonymousOverride;
    private Integer triggerType;
    private Date triggerTime;
    private String triggerCondition;
    private Long ruleId;
    private Integer bizType;
    private Long sourceTicketId;
    private Integer status;
    private Integer answerCount;
    private Integer validAnswerCount;
    private Integer reachCount;
}
