package org.dromara.survey.collect.service.dto;

import lombok.Data;
import org.dromara.survey.survey.service.dto.LogicRuleDto;
import org.dromara.survey.survey.service.dto.SurveyTextDto;
import org.dromara.survey.survey.service.dto.VersionQuestionDto;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * C 端作答页问卷详情 DTO
 */
@Data
public class AppSurveyDetailDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long surveyId;
    private Long versionId;
    private Integer versionNo;
    private String title;
    private String description;
    private String coverImage;
    private Integer anonymous;
    private Integer anonymityLevel;
    private Integer limitScope;
    private Integer answerMode;
    private Integer allowDraft;
    private Integer allowViewAfterSubmit;
    private Integer afterSubmitMode;
    private String thanksText;
    private String redirectUrl;
    private String redirectText;
    private Integer redirectDelaySeconds;
    private Integer minDurationSeconds;
    private Integer defaultLang;
    private List<Integer> supportedLangs;
    private Integer currentLang;
    private String layoutJson;
    private List<VersionQuestionDto> questions;
    private List<LogicRuleDto> logicRules;
    /** 统一视图文本（语言枚举码 → 该语言文案行） */
    private java.util.Map<Integer, List<SurveyTextDto>> texts;
    private Boolean textsPartial;
}
