package org.dromara.survey.collect.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;

import java.util.Date;

/**
 * 投放链接 survey_link
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_link")
public class SurveyLink extends SurveyBaseEntity {

    @TableId("id")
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
}
