package org.dromara.survey.collect.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.collect.domain.dto.SurveyDefenseLogDto;

/**
 * SurveyDefenseLog VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyDefenseLogDto.class)
public class SurveyDefenseLogVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private Long surveyId;
    private Long versionId;
    private String linkNo;
    private String sourceIpHash;
    private String deviceHash;
    private String hitPolicy;
    private String action;
    private String requestSummary;
    private Integer durationSeconds;
    private Date createTime;
}
