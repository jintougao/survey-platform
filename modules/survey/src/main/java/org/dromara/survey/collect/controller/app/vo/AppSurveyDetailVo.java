package org.dromara.survey.collect.controller.app.vo;

import lombok.Data;
import org.dromara.survey.survey.controller.web.vo.LogicRuleVo;
import org.dromara.survey.survey.controller.web.vo.SurveyTextVo;
import org.dromara.survey.survey.controller.web.vo.VersionQuestionVo;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Map;

@Data
public class AppSurveyDetailVo implements Serializable {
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
    private List<VersionQuestionVo> questions;
    private List<LogicRuleVo> logicRules;
    private Map<Integer, List<SurveyTextVo>> texts;
    private Boolean textsPartial;
}
