package org.dromara.survey.survey.service;

import org.dromara.survey.survey.service.dto.MissingTranslationDto;
import org.dromara.survey.survey.service.dto.SurveyTextDto;

import java.util.List;

/**
 * 版本多语言文本服务（统一视图 bizType 1..8）
 */
public interface ISurveyTextService {

    /**
     * 查询版本全部翻译（统一视图：版本级 survey_text + 题目库级 question_text 按关系行合成）
     */
    List<SurveyTextDto> listTexts(Long versionId);

    /**
     * 批量保存/更新翻译（仅草稿/已驳回版本可写；按 bizType 路由到 question_text / survey_text）
     */
    void saveTexts(Long versionId, List<SurveyTextDto> texts);

    /**
     * 保存版本语言配置（强制题目译文完整性校验）
     */
    void saveLangs(Long versionId, Integer defaultLang, List<Integer> supportLangs);

    /**
     * 预检题目译文完整性（langs 为空时取版本语言集合），返回缺失明细
     */
    List<MissingTranslationDto> validate(Long versionId, List<Integer> langs);
}
