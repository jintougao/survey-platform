package org.dromara.survey.collect.controller.web.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.collect.service.dto.SurveyDeliveryLogDto;

/**
 * SurveyDeliveryLog VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyDeliveryLogDto.class)
public class SurveyDeliveryLogVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private Long deliveryId;
    private Long ruleId;
    private String batchNo;
    private String channelCode;
    private String action;
    private Integer targetCount;
    private Integer successCount;
    private Integer failCount;
    private Integer status;
    private String contentSummary;
    private String dedupKey;
    private Long operatorId;
    private String operatorName;
    private Date startTime;
    private Date endTime;
    private String errorMsg;
    private Date createTime;
}
