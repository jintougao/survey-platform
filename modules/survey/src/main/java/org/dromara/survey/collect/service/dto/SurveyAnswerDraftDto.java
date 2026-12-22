package org.dromara.survey.collect.service.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 作答草稿 DTO
 */
@Data
public class SurveyAnswerDraftDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private Long surveyId;
    private Long versionId;
    private String draftKey;
    private Long userId;
    private String anonKey;
    private String answersJson;
    private String clientIp;
    private Integer saveCount;
    private Date expireTime;
    private Date createTime;
    private Date updateTime;
}
