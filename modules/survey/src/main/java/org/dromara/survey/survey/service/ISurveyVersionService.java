package org.dromara.survey.survey.service;

import org.dromara.survey.survey.domain.dto.SurveyVersionDto;
import org.dromara.survey.survey.domain.dto.SurveyVersionUpdateDto;

import java.util.Collection;
import java.util.Date;
import java.util.List;

/**
 * 问卷版本 Service（问卷版本域：仅维护 survey_version 表）
 */
public interface ISurveyVersionService {

    /**
     * 修改版本设置（仅草稿/已驳回版本可编辑；含语言配置完整性校验）
     *
     * @param dto 版本设置 DTO（id 为版本ID）
     * @return 更新后的版本 DTO
     */
    SurveyVersionDto update(SurveyVersionUpdateDto dto);

    /**
     * 查询问卷全部未删除版本（按版本号倒序）
     */
    List<SurveyVersionDto> listBySurvey(Long surveyId);

    /**
     * 查询版本（未删除），不存在时抛出异常
     */
    SurveyVersionDto getVersion(Long versionId);

    /**
     * 获取可编辑的版本（仅草稿或已驳回），否则抛出异常
     */
    SurveyVersionDto getEditableVersion(Long versionId);

    /**
     * 查询问卷最新已审批通过的版本（生效 / 已被替代 / 已下线中版本号最大者）
     */
    SurveyVersionDto findLatestApproved(Long surveyId);

    /**
     * 批量查询各问卷最新已审批通过的版本（每问卷一条）
     */
    List<SurveyVersionDto> listLatestApprovedBySurveyIds(Collection<Long> surveyIds);

    /**
     * 新建草稿版本行（校验版本设置；状态 / 计数 / 时间由服务端重置）
     *
     * @param draft 版本设置（surveyId / versionNo / versionName 等）
     * @return 新建后的版本 DTO（含 ID）
     */
    SurveyVersionDto createDraft(SurveyVersionDto draft);

    /**
     * 按源版本重置草稿版本设置（保留草稿 ID / 版本号 / 备注名 / 创建信息）
     *
     * @param draftId 草稿版本ID
     * @param source  源版本 DTO
     */
    void resetDraftSettings(Long draftId, SurveyVersionDto source);

    /**
     * 刷新版本题目数冗余
     */
    void updateQuestionCount(Long versionId, int questionCount);

    /**
     * 更新版本语言配置（仅草稿/已驳回版本；调用方负责译文完整性校验）
     */
    void updateLangs(Long versionId, Integer defaultLang, List<Integer> supportLangs);

    /**
     * 提交审批前的版本设置校验（不含题目 / 逻辑规则）
     */
    void validateSettingsForSubmit(Long versionId);

    /**
     * 提交审批：版本置为待审批并记录提审时间
     */
    void markPendingApproval(Long versionId, Date submitTime);

    /**
     * 审批驳回：待审批版本置为已驳回
     */
    void markRejectedIfPending(Long versionId);

    /**
     * 撤回审批：待审批版本恢复草稿
     */
    void revertPendingToDraft(Long versionId);

    /**
     * 审批通过：版本生效并记录生效时间
     */
    void activateVersion(Long versionId, Date approvedTime);

    /**
     * 旧生效版本置为已被替代
     */
    void markSuperseded(Long versionId);

    /**
     * 彻底删除问卷下全部版本行（回收站彻底删除用）
     */
    void deleteBySurvey(Long surveyId);
}
