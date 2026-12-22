package org.dromara.survey.analysis.service;

import org.dromara.survey.analysis.service.dto.SurveyStatDto;

/**
 * 问卷统计服务
 */
public interface ISurveyStatService {

    /**
     * 按问卷/版本统计（versionId 为空取当前生效版本）
     */
    SurveyStatDto stat(Long surveyId, Long versionId);
}
