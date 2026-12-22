package org.dromara.survey.survey.service.dto;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 修改问卷版本设置 Service 入参 DTO
 */
@Data
public class SurveyVersionUpdateDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;
    private String versionName;
    private String title;
    private String description;
    private String coverImage;
    private Integer anonymous;
    private Integer oneResponse;
    private Integer limitScope;
    private Integer answerMode;
    private Integer bizKeyType;
    private Date startTime;
    private Date endTime;
    private JsonNode layoutJson;
    private Integer anonymityLevel;
    private Integer timeMode;
    private Integer startMode;
    private Integer cycleType;
    private Integer afterSubmitMode;
    private String thanksText;
    private String redirectUrl;
    private String redirectText;
    private Integer redirectDelaySeconds;
    private Integer allowDraft;
    private Integer allowViewAfterSubmit;
    private Integer modifyWindow;
    private JsonNode uniqueFields;
    private Integer dailyLimit;
    private Integer totalLimit;
    private JsonNode rateLimitJson;
    private Integer minDurationSeconds;
    private Integer autoDispatch;
    private JsonNode dispatchDefaultJson;
    private Integer defaultLang;
    private List<Integer> supportLangs;
}
