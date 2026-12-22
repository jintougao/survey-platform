package org.dromara.survey.collect.controller.app.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

@Data
public class SurveyEntryVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long surveyId;
    private Long versionId;
    private String title;
    private String description;
    private String coverImage;
    private Integer anonymityLevel;
    private Integer entryStatus;
    private String entryStatusLabel;
    private Long remainingDays;
}
