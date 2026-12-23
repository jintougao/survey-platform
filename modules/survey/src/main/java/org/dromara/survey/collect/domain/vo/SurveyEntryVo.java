package org.dromara.survey.collect.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

@Data
public class SurveyEntryVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 问卷ID
     */
    private Long surveyId;
    /**
     * 当前生效版本ID
     */
    private Long versionId;
    /**
     * 版本标题快照
     */
    private String title;
    /**
     * 问卷说明（富文本）
     */
    private String description;
    /**
     * 封面快照URL
     */
    private String coverImage;
    /**
     * 1完全匿名 2半匿名 3可追溯实名
     */
    private Integer anonymityLevel;
    /**
     * 入口状态：0进行中 1未开始 2已结束 3已失效
     */
    private Integer entryStatus;
    /**
     * 入口状态文案
     */
    private String entryStatusLabel;
    /**
     * 距结束剩余天数（向上取整）
     */
    private Long remainingDays;
}
