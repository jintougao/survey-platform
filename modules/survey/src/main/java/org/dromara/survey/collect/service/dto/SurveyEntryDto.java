package org.dromara.survey.collect.service.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 入口解析 DTO（链接校验结果）
 */
@Data
public class SurveyEntryDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long surveyId;
    private Long versionId;
    private String title;
    private String description;
    private String coverImage;
    private Integer anonymityLevel;
    /** 0进行中 1未开始 2已结束 3已失效 */
    private Integer entryStatus;
    private String entryStatusLabel;
    private Long remainingDays;
}
