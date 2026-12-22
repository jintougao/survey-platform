package org.dromara.survey.collect.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.survey.collect.domain.SurveyLink;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 投放链接 DTO
 */
@Data
@AutoMapper(target = SurveyLink.class)
public class SurveyLinkDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private String linkNo;
    private Long surveyId;
    private Long versionId;
    private Long deliveryId;
    private Integer linkType;
    private String token;
    private String sign;
    private Date expireTime;
    private String accessControl;
    private String channelCode;
    private Integer lang;
    private Integer status;
    private Long creator;
    private Date createTime;
    private Long updater;
    private Date updateTime;
}
