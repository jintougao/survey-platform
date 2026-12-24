package org.dromara.survey.survey.service.impl;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.survey.survey.domain.dto.ApprovalSubmitResultDto;
import org.dromara.survey.survey.domain.dto.FromTemplateDto;
import org.dromara.survey.survey.domain.dto.LogicRuleDto;
import org.dromara.survey.survey.domain.dto.MissingTranslationDto;
import org.dromara.survey.survey.domain.dto.QuestionBatchSaveDto;
import org.dromara.survey.survey.domain.dto.SurveyCreateResultDto;
import org.dromara.survey.survey.domain.dto.SurveyDesignSaveDto;
import org.dromara.survey.survey.domain.dto.SurveyDetailStatisticsDto;
import org.dromara.survey.survey.domain.dto.SurveyDto;
import org.dromara.survey.survey.domain.dto.SurveyPreviewDto;
import org.dromara.survey.survey.domain.dto.SurveySaveDto;
import org.dromara.survey.survey.domain.dto.SurveyTemplateDto;
import org.dromara.survey.survey.domain.dto.SurveyTemplateSnapshotDto;
import org.dromara.survey.survey.domain.dto.SurveyTemplateVersionDto;
import org.dromara.survey.survey.domain.dto.SurveyVersionDto;
import org.dromara.survey.survey.domain.dto.SurveyVersionHistoryDto;
import org.dromara.survey.survey.domain.dto.SurveyVersionUpdateDto;
import org.dromara.survey.survey.domain.dto.VersionApprovalBriefDto;
import org.dromara.survey.survey.domain.dto.VersionQuestionDto;
import org.dromara.survey.survey.domain.enums.SurveyLangEnum;
import org.dromara.survey.survey.domain.enums.SurveyStatusEnum;
import org.dromara.survey.survey.domain.enums.VersionStatusEnum;
import org.dromara.survey.survey.service.ISurveyApprovalService;
import org.dromara.survey.survey.service.ISurveyDesignService;
import org.dromara.survey.survey.service.ISurveyQuestionService;
import org.dromara.survey.survey.service.ISurveyService;
import org.dromara.survey.survey.service.ISurveyTemplateService;
import org.dromara.survey.survey.service.ISurveyTextService;
import org.dromara.survey.survey.service.ISurveyVersionService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 问卷设计应用服务实现（跨领域编排，不直接访问 Mapper）
 */
@RequiredArgsConstructor
@Service
public class SurveyDesignServiceImpl implements ISurveyDesignService {

    private final ISurveyService surveyService;
    private final ISurveyVersionService surveyVersionService;
    private final ISurveyQuestionService surveyQuestionService;
    private final ISurveyTextService surveyTextService;
    private final ISurveyApprovalService surveyApprovalService;
    private final ISurveyTemplateService surveyTemplateService;

    /**
     * 新建问卷（自动创建 V1 草稿版本；可选模板快照题目 + 批量初始题目）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public SurveyCreateResultDto createSurvey(SurveySaveDto dto) {
        if (dto == null) {
            throw new ServiceException("问卷信息不能为空");
        }
        // 解析模板快照（未传模板版本时返回 null）
        SurveyTemplateSnapshotDto snapshot = surveyTemplateService.resolveSnapshot(dto.getTemplateVersionId());
        // 创建问卷基础信息并记录来源模板
        SurveyDto survey = surveyService.createBasic(dto,
            snapshot == null ? null : snapshot.getTemplateId(),
            snapshot == null ? null : snapshot.getTemplateVersionNo());

        // 创建 V1 草稿版本（应用默认设置与模板布局）
        SurveyVersionDto version = surveyVersionService.createDraft(buildInitialVersionSpec(survey, dto, snapshot));
        if (snapshot != null) {
            // 复制模板题目与逻辑规则（按新旧关系行 ID 重映射）
            Map<Long, Long> relationIdMap = surveyQuestionService.copyTemplateQuestions(
                snapshot.getQuestions(), survey.getId(), version.getId(), version.getVersionNo());
            surveyQuestionService.copyTemplateLogicRules(snapshot.getLogicRules(), survey.getId(),
                version.getId(), version.getVersionNo(), relationIdMap);
        }
        // 追加批量初始题目
        surveyQuestionService.appendInitialQuestions(version.getId(), dto.getQuestions());

        // 刷新版本题目数冗余
        int questionCount = (int) surveyQuestionService.countEnabledQuestions(version.getId());
        surveyVersionService.updateQuestionCount(version.getId(), questionCount);
        // 模板或初始题目存在时，校验版本语言集合译文完整性
        if (snapshot != null || (dto.getQuestions() != null && !dto.getQuestions().isEmpty())) {
            surveyTextService.assertTranslationsComplete(version.getId(), version.getSupportLangs());
        }

        SurveyCreateResultDto result = buildCreateResult(survey.getId(), version);
        result.setQuestionCount(questionCount);
        if (snapshot != null) {
            result.setSourceTemplateId(snapshot.getTemplateId());
            result.setSourceTemplateVersionNo(snapshot.getTemplateVersionNo());
        }
        return result;
    }

    /**
     * 引用模板创建问卷（复制模板快照题目与逻辑规则到 V1 草稿版本）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public SurveyCreateResultDto createFromTemplate(FromTemplateDto dto) {
        if (dto == null || dto.getTemplateVersionId() == null) {
            throw new ServiceException("模板版本不能为空");
        }
        SurveyTemplateVersionDto version = surveyTemplateService.getVersion(dto.getTemplateVersionId());
        SurveyTemplateDto template = surveyTemplateService.get(version.getTemplateId());
        // 读取模板版本与模板并回填问卷入参（显式传参优先，未传回退模板默认设置）
        SurveySaveDto saveDto = new SurveySaveDto();
        saveDto.setTitle(StringUtils.isNotBlank(dto.getTitle()) ? dto.getTitle() : version.getTitle());
        saveDto.setDeptId(dto.getDeptId());
        saveDto.setDeptName(dto.getDeptName());
        saveDto.setSurveyType(dto.getSurveyType());
        saveDto.setVersionName("引用模板: " + template.getName() + " V" + version.getVersionNo());
        saveDto.setAnonymous(dto.getAnonymous() != null ? dto.getAnonymous() : version.getAnonymous());
        saveDto.setOneResponse(dto.getOneResponse() != null ? dto.getOneResponse() : version.getOneResponse());
        saveDto.setLimitScope(dto.getLimitScope() != null ? dto.getLimitScope() : version.getLimitScope());
        saveDto.setAnswerMode(dto.getAnswerMode() != null ? dto.getAnswerMode() : version.getAnswerMode());
        saveDto.setBizKeyType(dto.getBizKeyType() != null ? dto.getBizKeyType() : version.getBizKeyType());
        saveDto.setDescription(template.getDescription());
        saveDto.setTemplateVersionId(dto.getTemplateVersionId());
        // 复用新建问卷流程（含模板快照题目/规则复制）
        return createSurvey(saveDto);
    }

    /**
     * 构建新建问卷 V1 草稿版本入参（问卷入参 + 默认设置 + 模板布局）
     */
    private SurveyVersionDto buildInitialVersionSpec(SurveyDto survey, SurveySaveDto dto,
                                                     SurveyTemplateSnapshotDto snapshot) {
        // 版本号固定为 1，默认设置按新建版本基线填充
        SurveyVersionDto spec = new SurveyVersionDto();
        spec.setSurveyId(survey.getId());
        spec.setVersionNo(1);
        spec.setVersionName(StringUtils.isNotBlank(dto.getVersionName())
            ? dto.getVersionName() : autoVersionName(1));
        spec.setTitle(dto.getTitle());
        spec.setDescription(dto.getDescription());
        spec.setCoverImage(dto.getCoverImage());
        spec.setAnonymous(dto.getAnonymous() == null ? 0 : dto.getAnonymous());
        spec.setOneResponse(dto.getOneResponse() == null ? 1 : dto.getOneResponse());
        spec.setLimitScope(dto.getLimitScope() == null ? 1 : dto.getLimitScope());
        spec.setAnswerMode(dto.getAnswerMode() == null ? 1 : dto.getAnswerMode());
        spec.setBizKeyType(dto.getBizKeyType() == null ? 0 : dto.getBizKeyType());
        spec.setStartTime(dto.getStartTime());
        spec.setEndTime(dto.getEndTime());
        spec.setAnonymityLevel(2);
        spec.setTimeMode(1);
        spec.setStartMode(1);
        spec.setAfterSubmitMode(1);
        spec.setRedirectDelaySeconds(3);
        spec.setAllowDraft(1);
        spec.setAllowViewAfterSubmit(0);
        spec.setDailyLimit(0);
        spec.setTotalLimit(0);
        spec.setMinDurationSeconds(0);
        spec.setAutoDispatch(0);
        spec.setDefaultLang(dto.getDefaultLang() == null ? SurveyLangEnum.ZH_CN.getCode() : dto.getDefaultLang());
        spec.setSupportLangs(dto.getSupportLangs());
        // 模板布局随版本初始化
        if (snapshot != null && snapshot.getLayoutJson() != null) {
            spec.setLayoutJson(snapshot.getLayoutJson());
        }
        return spec;
    }

    /**
     * 版本详情（设计器加载 / 编辑回显：问卷基本信息 + 版本设置 + 题目 + 逻辑规则 + 全部翻译）
     */
    @Override
    public SurveyPreviewDto detail(Long versionId) {
        return buildPreview(surveyVersionService.getVersion(versionId), true);
    }

    /**
     * 版本只读预览（仅启用题目；其余同详情）
     */
    @Override
    public SurveyPreviewDto preview(Long versionId) {
        return buildPreview(surveyVersionService.getVersion(versionId), false);
    }

    /**
     * 组装版本设计详情（版本 + 问卷 + 题目 + 逻辑规则 + 全部翻译）
     */
    private SurveyPreviewDto buildPreview(SurveyVersionDto version, boolean includeDisabled) {
        // includeDisabled=true 为设计器回显（含停用题），false 为只读预览（仅启用题）
        SurveyPreviewDto preview = new SurveyPreviewDto();
        preview.setVersion(version);
        preview.setSurvey(surveyService.getBasic(version.getSurveyId()));
        List<VersionQuestionDto> questions = surveyQuestionService.listVersionQuestions(version.getId(), includeDisabled);
        List<LogicRuleDto> logicRules = surveyQuestionService.listLogicRules(version.getId());
        preview.setQuestions(questions);
        preview.setLogicRules(logicRules);
        preview.setTexts(surveyTextService.listTexts(version.getId()));
        preview.setStatistics(buildDetailStatistics(version, questions, logicRules));
        return preview;
    }

    /**
     * 统计版本题目总数/必填题数/题型数/逻辑规则数/启用语言种数
     */
    private SurveyDetailStatisticsDto buildDetailStatistics(SurveyVersionDto version,
                                                             List<VersionQuestionDto> questions,
                                                             List<LogicRuleDto> logicRules) {
        SurveyDetailStatisticsDto stats = new SurveyDetailStatisticsDto();
        int requiredCount = 0;
        Set<Integer> questionTypes = new HashSet<>();
        for (VersionQuestionDto question : questions) {
            // 必答题按 required=1 计数（不展开条件必填规则）
            if (Integer.valueOf(1).equals(question.getRequired())) {
                requiredCount++;
            }
            // 题型去重计数
            if (question.getQuestionType() != null) {
                questionTypes.add(question.getQuestionType());
            }
        }
        // 启用语言种数：版本 supportLangs 去重并包含 defaultLang
        Set<Integer> langs = new HashSet<>();
        if (version.getSupportLangs() != null) {
            langs.addAll(version.getSupportLangs());
        }
        if (version.getDefaultLang() != null) {
            langs.add(version.getDefaultLang());
        }
        stats.setQuestionCount(questions.size());
        stats.setRequiredQuestionCount(requiredCount);
        stats.setQuestionTypeCount(questionTypes.size());
        stats.setLogicRuleCount(logicRules == null ? 0 : logicRules.size());
        stats.setEnabledLanguageCount(langs.size());
        return stats;
    }

    /**
     * 问卷历史版本列表（含版本设置、题目、逻辑规则、审批人与当前版本标识）
     */
    @Override
    public List<SurveyVersionHistoryDto> listVersions(Long surveyId) {
        List<SurveyVersionDto> versions = surveyVersionService.listBySurvey(surveyId);
        if (versions.isEmpty()) {
            return new ArrayList<>();
        }
        SurveyDto survey = surveyService.getBasic(surveyId);
        // 按版本归并最近一次审批人/审批时间
        Map<Long, VersionApprovalBriefDto> briefs = new HashMap<>();
        for (VersionApprovalBriefDto brief : surveyApprovalService.listLatestApprovalBriefs(surveyId)) {
            if (brief.getVersionId() != null) {
                briefs.put(brief.getVersionId(), brief);
            }
        }
        // 组装历史版本：是否当前生效版本 + 题目/逻辑规则
        List<SurveyVersionHistoryDto> result = new ArrayList<>(versions.size());
        for (SurveyVersionDto version : versions) {
            SurveyVersionHistoryDto dto = new SurveyVersionHistoryDto();
            dto.setVersion(version);
            dto.setSurveyType(survey.getSurveyType());
            dto.setCurrent(Objects.equals(survey.getActiveVersionId(), version.getId()));
            VersionApprovalBriefDto brief = briefs.get(version.getId());
            if (brief != null) {
                dto.setApproverName(brief.getApproverName());
                dto.setApproveTime(brief.getApproveTime());
            }
            dto.setQuestions(surveyQuestionService.listVersionQuestions(version.getId(), true));
            dto.setLogicRules(surveyQuestionService.listLogicRules(version.getId()));
            result.add(dto);
        }
        return result;
    }

    /**
     * 查询版本逻辑规则（设计器回显）
     */
    @Override
    public List<LogicRuleDto> listLogicRules(Long versionId) {
        return surveyQuestionService.listLogicRules(versionId);
    }

    /**
     * 预检题目译文完整性
     */
    @Override
    public List<MissingTranslationDto> validateTexts(Long versionId, List<Integer> langs) {
        return surveyTextService.validate(versionId, langs);
    }

    /**
     * 修改版本设置（仅草稿/已驳回版本可编辑）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateVersionSettings(SurveyVersionUpdateDto dto) {
        applyVersionSettings(dto);
    }

    /**
     * 保存设计（草稿）或发布（保存后提交审批）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public SurveyCreateResultDto saveDesign(Long surveyId, Long sourceVersionId, SurveyDesignSaveDto dto) {
        SurveyDesignSaveDto save = dto == null ? new SurveyDesignSaveDto() : dto;
        SurveyDto survey = surveyService.getBasic(surveyId);
        // 已删除问卷不可保存设计
        if (SurveyStatusEnum.DELETED.getCode().equals(survey.getStatus())) {
            throw new ServiceException("问卷不存在");
        }

        // 1. 新建或更新草稿版本
        // 打开草稿/驳回版本（待审批时阻断），失败直接返回
        SurveyCreateResultDto result = openDraftVersion(survey, sourceVersionId);
        if (Boolean.FALSE.equals(result.getSuccess())) {
            return result;
        }
        Long versionId = result.getVersionId();

        // 2. 题目与逻辑关系
        if (save.getQuestions() != null || save.getLogicRules() != null) {
            QuestionBatchSaveDto batch = new QuestionBatchSaveDto();
            batch.setQuestions(save.getQuestions());
            batch.setLogicRules(save.getLogicRules());
            surveyQuestionService.batchSave(versionId, batch);
        }

        // 3. 版本全部翻译
        if (save.getTexts() != null) {
            surveyTextService.saveTexts(versionId, save.getTexts());
        }

        // 4. 版本外观与设置（放最后：含语言完整性与设置校验，基于最新题目与翻译）
        if (save.getVersion() != null) {
            SurveyVersionUpdateDto settings = save.getVersion();
            settings.setId(versionId);
            applyVersionSettings(settings);
        }

        // 5. 发布 = 保存并提交审批
        if (Boolean.TRUE.equals(save.getPublish())) {
            ApprovalSubmitResultDto approval = surveyApprovalService.submit(versionId, save.getSubmitNote());
            result.setApproval(approval);
        }

        result.setQuestionCount((int) surveyQuestionService.countEnabledQuestions(versionId));
        result.setSuccess(true);
        return result;
    }

    /**
     * 应用版本设置并在标题变更时同步问卷主表标题
     */
    private void applyVersionSettings(SurveyVersionUpdateDto dto) {
        SurveyVersionDto updated = surveyVersionService.update(dto);
        // 版本设置更新后，标题变更时同步回写问卷主表标题
        if (dto != null && dto.getTitle() != null
            && updated != null && updated.getSurveyId() != null) {
            surveyService.updateTitle(updated.getSurveyId(), updated.getTitle());
        }
    }

    /**
     * 打开设计目标版本：存在草稿版本时更新草稿；存在已驳回版本时编辑该版本（重新提交沿用同一版本）；存在待审批版本时阻断；否则新建草稿版本
     */
    private SurveyCreateResultDto openDraftVersion(SurveyDto survey, Long sourceVersionId) {
        Long surveyId = survey.getId();
        List<SurveyVersionDto> versions = surveyVersionService.listBySurvey(surveyId);

        // 存在草稿版本：更新操作，仅允许更新草稿版本
        SurveyVersionDto draft = null;
        for (SurveyVersionDto version : versions) {
            if (VersionStatusEnum.DRAFT.getCode().equals(version.getStatus())) {
                draft = version;
                break;
            }
        }
        if (draft != null) {
            // 指定了不同的源版本：按源版本重置草稿内容
            if (sourceVersionId != null && !draft.getId().equals(sourceVersionId)) {
                resetDraftFromSource(surveyId, draft, requireSourceVersion(versions, sourceVersionId));
            }
            SurveyCreateResultDto result = buildCreateResult(surveyId, draft);
            result.setQuestionCount((int) surveyQuestionService.countEnabledQuestions(draft.getId()));
            return result;
        }

        // 存在待审批版本：不允许编辑或新建，返回阻塞版本信息
        for (SurveyVersionDto version : versions) {
            if (VersionStatusEnum.PENDING_APPROVAL.getCode().equals(version.getStatus())) {
                return createFail(surveyId, version,
                    "当前已有待审批版本V" + version.getVersionNo() + "，不能新建版本，请等待审批完成");
            }
        }

        // 存在已驳回版本：编辑该版本后重新提交审批（沿用同一版本，版本号不变，仅审批轮次递增）
        for (SurveyVersionDto version : versions) {
            if (VersionStatusEnum.REJECTED.getCode().equals(version.getStatus())) {
                // 指定了不同的源版本：按源版本重置已驳回版本内容
                if (sourceVersionId != null && !version.getId().equals(sourceVersionId)) {
                    resetDraftFromSource(surveyId, version, requireSourceVersion(versions, sourceVersionId));
                }
                SurveyCreateResultDto result = buildCreateResult(surveyId, version);
                result.setQuestionCount((int) surveyQuestionService.countEnabledQuestions(version.getId()));
                return result;
            }
        }

        // 无草稿/待审批/已驳回版本：基于源版本（或最新版本）新建下一版本草稿
        SurveyVersionDto source;
        if (sourceVersionId != null) {
            source = requireSourceVersion(versions, sourceVersionId);
        } else {
            source = versions.isEmpty() ? null : versions.get(0);
        }

        // 版本号在问卷已创建最大版本号上递增
        int nextVersionNo = (survey.getLatestVersionNo() == null ? 0 : survey.getLatestVersionNo()) + 1;
        SurveyVersionDto draftSpec = new SurveyVersionDto();
        if (source != null) {
            BeanUtils.copyProperties(source, draftSpec);
        } else {
            // 新建草稿版本默认设置
            draftSpec.setTitle(survey.getTitle());
            draftSpec.setCoverImage(survey.getCoverImage());
            draftSpec.setAnonymous(0);
            draftSpec.setOneResponse(1);
            draftSpec.setLimitScope(1);
            draftSpec.setAnswerMode(1);
            draftSpec.setBizKeyType(0);
            draftSpec.setAnonymityLevel(2);
            draftSpec.setTimeMode(1);
            draftSpec.setStartMode(1);
            draftSpec.setAfterSubmitMode(1);
            draftSpec.setRedirectDelaySeconds(3);
            draftSpec.setAllowDraft(1);
            draftSpec.setAllowViewAfterSubmit(0);
            draftSpec.setDailyLimit(0);
            draftSpec.setTotalLimit(0);
            draftSpec.setMinDurationSeconds(0);
            draftSpec.setAutoDispatch(0);
            draftSpec.setDefaultLang(SurveyLangEnum.ZH_CN.getCode());
            draftSpec.setSupportLangs(List.of(SurveyLangEnum.ZH_CN.getCode()));
        }
        draftSpec.setSurveyId(surveyId);
        draftSpec.setVersionNo(nextVersionNo);
        draftSpec.setVersionName(autoVersionName(nextVersionNo));
        draftSpec.setSupportLangs(draftSpec.getSupportLangs() == null ? null : new ArrayList<>(draftSpec.getSupportLangs()));

        SurveyVersionDto created = surveyVersionService.createDraft(draftSpec);
        if (source != null) {
            // 复制源版本题目/逻辑规则/文案
            copyVersionContent(surveyId, source, created);
        }
        // 同步新版本题目数与问卷最新版本号
        int enabledCount = (int) surveyQuestionService.countEnabledQuestions(created.getId());
        surveyVersionService.updateQuestionCount(created.getId(), enabledCount);
        surveyService.updateLatestVersionNo(surveyId, nextVersionNo);

        SurveyCreateResultDto result = buildCreateResult(surveyId, created);
        result.setQuestionCount(enabledCount);
        return result;
    }

    /**
     * 按源版本重置草稿内容（题目关系、逻辑规则、版本级文案、版本设置）
     */
    private void resetDraftFromSource(Long surveyId, SurveyVersionDto draft, SurveyVersionDto source) {
        // 先清空草稿现有题目关系/逻辑规则/版本文案，再从源版本复制并回写题量
        surveyQuestionService.clearVersionRelations(draft.getId());
        surveyQuestionService.clearLogicRules(draft.getId());
        surveyTextService.clearVersionTexts(draft.getId());
        surveyVersionService.resetDraftSettings(draft.getId(), source);
        copyVersionContent(surveyId, source, draft);
        surveyVersionService.updateQuestionCount(draft.getId(),
            (int) surveyQuestionService.countEnabledQuestions(draft.getId()));
    }

    /**
     * 复制源版本设计内容到目标版本（题目关系 → 逻辑规则 → 版本级文案）
     */
    private void copyVersionContent(Long surveyId, SurveyVersionDto source, SurveyVersionDto target) {
        // 题目关系复制产生的新旧关系行 ID 映射供逻辑规则与文案重映射使用
        Map<Long, Long> relationIdMap = surveyQuestionService.copyVersionRelations(
            source.getId(), target.getId(), surveyId, target.getVersionNo());
        surveyQuestionService.copyLogicRules(source.getId(), target.getId(), surveyId, target.getVersionNo(), relationIdMap);
        surveyTextService.copyVersionTexts(source.getId(), target.getId(), surveyId, relationIdMap);
    }

    /**
     * 校验并返回源版本（须为当前问卷未删除版本）
     */
    private SurveyVersionDto requireSourceVersion(List<SurveyVersionDto> versions, Long sourceVersionId) {
        for (SurveyVersionDto version : versions) {
            if (version.getId().equals(sourceVersionId)) {
                return version;
            }
        }
        throw new ServiceException("源版本不存在");
    }

    /**
     * 构造新建版本失败结果（携带阻塞版本信息）
     */
    private SurveyCreateResultDto createFail(Long surveyId, SurveyVersionDto blocking, String message) {
        SurveyCreateResultDto result = new SurveyCreateResultDto();
        result.setSurveyId(surveyId);
        result.setVersionId(blocking.getId());
        result.setVersionNo(blocking.getVersionNo());
        result.setSuccess(false);
        result.setMessage(message);
        return result;
    }

    /**
     * 构造版本结果
     */
    private SurveyCreateResultDto buildCreateResult(Long surveyId, SurveyVersionDto version) {
        SurveyCreateResultDto result = new SurveyCreateResultDto();
        result.setSurveyId(surveyId);
        result.setVersionId(version.getId());
        result.setVersionNo(version.getVersionNo());
        result.setSuccess(true);
        return result;
    }

    /**
     * 自动创建版本的默认备注名
     */
    private String autoVersionName(int versionNo) {
        return "系统自动创建版本V" + versionNo;
    }
}
