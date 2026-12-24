package org.dromara.survey.survey.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.survey.support.utils.JsonSupport;
import org.dromara.survey.support.utils.SurveyAuditHelper;
import org.dromara.survey.survey.domain.SurveyVersion;
import org.dromara.survey.survey.domain.enums.SurveyLangEnum;
import org.dromara.survey.survey.domain.enums.VersionStatusEnum;
import org.dromara.survey.survey.domain.dto.SurveyVersionDto;
import org.dromara.survey.survey.domain.dto.SurveyVersionUpdateDto;
import org.dromara.survey.survey.mapper.SurveyVersionMapper;
import org.dromara.survey.survey.service.ISurveyVersionService;
import org.dromara.survey.survey.support.TranslationCompletenessChecker;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 问卷版本 Service 实现（仅维护 survey_version 表）
 */
@RequiredArgsConstructor
@Service
public class SurveyVersionServiceImpl implements ISurveyVersionService {

    private static final int LAYOUT_MAX_SIZE_KB = 64;
    private static final List<Integer> APPROVED_STATUSES = List.of(
        VersionStatusEnum.ACTIVE.getCode(),
        VersionStatusEnum.SUPERSEDED.getCode(),
        VersionStatusEnum.OFFLINE.getCode());

    private final SurveyVersionMapper surveyVersionMapper;
    private final TranslationCompletenessChecker translationCompletenessChecker;

    /**
     * 修改版本设置（仅草稿/已驳回版本可编辑；含语言配置完整性校验）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public SurveyVersionDto update(SurveyVersionUpdateDto dto) {
        SurveyVersion version = requireEditableEntity(dto.getId());

        // 基础字段与收集设置逐项校验后覆盖（未传字段保持不变）
        if (dto.getVersionName() != null) {
            if (dto.getVersionName().length() > 200) {
                throw new ServiceException("版本备注名长度不能超过200个字符");
            }
            version.setVersionName(dto.getVersionName());
        }
        if (dto.getTitle() != null) {
            if (StringUtils.isBlank(dto.getTitle())) {
                throw new ServiceException("版本标题不能为空");
            }
            if (dto.getTitle().length() > 200) {
                throw new ServiceException("版本标题长度不能超过200个字符");
            }
            version.setTitle(dto.getTitle());
        }
        if (dto.getDescription() != null) {
            version.setDescription(dto.getDescription());
        }
        if (dto.getCoverImage() != null) {
            version.setCoverImage(dto.getCoverImage());
        }
        if (dto.getAnonymous() != null) {
            version.setAnonymous(dto.getAnonymous());
        }
        if (dto.getOneResponse() != null) {
            version.setOneResponse(dto.getOneResponse());
        }
        if (dto.getLimitScope() != null) {
            version.setLimitScope(dto.getLimitScope());
        }
        if (dto.getAnswerMode() != null) {
            version.setAnswerMode(dto.getAnswerMode());
        }
        if (dto.getBizKeyType() != null) {
            version.setBizKeyType(dto.getBizKeyType());
        }
        if (dto.getStartTime() != null) {
            version.setStartTime(dto.getStartTime());
        }
        if (dto.getEndTime() != null) {
            version.setEndTime(dto.getEndTime());
        }
        // 时间窗口校验：开始须早于结束
        if (version.getStartTime() != null && version.getEndTime() != null
            && !version.getStartTime().before(version.getEndTime())) {
            throw new ServiceException("采集开始时间必须早于结束时间");
        }
        // 布局 JSON 大小限制
        if (dto.getLayoutJson() != null) {
            String layout = JsonSupport.toJson(dto.getLayoutJson());
            if (layout != null && layout.getBytes(StandardCharsets.UTF_8).length > LAYOUT_MAX_SIZE_KB * 1024L) {
                throw new ServiceException("画布布局 JSON 不能超过" + LAYOUT_MAX_SIZE_KB + "KB");
            }
            version.setLayoutJson(layout);
        }
        if (dto.getAnonymityLevel() != null) {
            if (dto.getAnonymityLevel() < 1 || dto.getAnonymityLevel() > 3) {
                throw new ServiceException("匿名方式非法");
            }
            version.setAnonymityLevel(dto.getAnonymityLevel());
        }
        if (dto.getTimeMode() != null) {
            if (dto.getTimeMode() < 1 || dto.getTimeMode() > 3) {
                throw new ServiceException("问卷周期类型非法");
            }
            version.setTimeMode(dto.getTimeMode());
        }
        if (dto.getStartMode() != null) {
            if (dto.getStartMode() != 1 && dto.getStartMode() != 2) {
                throw new ServiceException("开始方式非法");
            }
            version.setStartMode(dto.getStartMode());
        }
        if (dto.getCycleType() != null) {
            if (dto.getCycleType() < 1 || dto.getCycleType() > 4) {
                throw new ServiceException("周期类型非法");
            }
            version.setCycleType(dto.getCycleType());
        }
        if (dto.getAfterSubmitMode() != null) {
            if (dto.getAfterSubmitMode() < 1 || dto.getAfterSubmitMode() > 3) {
                throw new ServiceException("提交后显示方式非法");
            }
            version.setAfterSubmitMode(dto.getAfterSubmitMode());
        }
        if (dto.getThanksText() != null) {
            if (dto.getThanksText().length() > 1000) {
                throw new ServiceException("感谢语长度不能超过1000个字符");
            }
            version.setThanksText(dto.getThanksText());
        }
        if (dto.getRedirectUrl() != null) {
            validateRedirectUrl(dto.getRedirectUrl());
            version.setRedirectUrl(dto.getRedirectUrl());
        }
        if (dto.getRedirectText() != null) {
            if (dto.getRedirectText().length() > 200) {
                throw new ServiceException("跳转按钮文案长度不能超过200个字符");
            }
            version.setRedirectText(dto.getRedirectText());
        }
        if (dto.getRedirectDelaySeconds() != null) {
            if (dto.getRedirectDelaySeconds() < 0) {
                throw new ServiceException("跳转倒计时不能为负数");
            }
            version.setRedirectDelaySeconds(dto.getRedirectDelaySeconds());
        }
        if (dto.getAllowDraft() != null) {
            version.setAllowDraft(dto.getAllowDraft());
        }
        if (dto.getAllowViewAfterSubmit() != null) {
            version.setAllowViewAfterSubmit(dto.getAllowViewAfterSubmit());
        }
        if (dto.getModifyWindow() != null) {
            if (dto.getModifyWindow() < 1 || dto.getModifyWindow() > 5) {
                throw new ServiceException("修改窗口配置非法");
            }
            version.setModifyWindow(dto.getModifyWindow());
        }
        if (dto.getUniqueFields() != null) {
            version.setUniqueFields(JsonSupport.toJson(dto.getUniqueFields()));
        }
        if (dto.getDailyLimit() != null) {
            if (dto.getDailyLimit() < 0) {
                throw new ServiceException("每日提交上限不能为负数");
            }
            version.setDailyLimit(dto.getDailyLimit());
        }
        if (dto.getTotalLimit() != null) {
            if (dto.getTotalLimit() < 0) {
                throw new ServiceException("每人总答题上限不能为负数");
            }
            version.setTotalLimit(dto.getTotalLimit());
        }
        if (dto.getRateLimitJson() != null) {
            version.setRateLimitJson(JsonSupport.toJson(dto.getRateLimitJson()));
        }
        if (dto.getMinDurationSeconds() != null) {
            if (dto.getMinDurationSeconds() < 0) {
                throw new ServiceException("最短合理时长不能为负数");
            }
            version.setMinDurationSeconds(dto.getMinDurationSeconds());
        }
        if (dto.getAutoDispatch() != null) {
            if (dto.getAutoDispatch() < 0 || dto.getAutoDispatch() > 2) {
                throw new ServiceException("自动下发配置非法");
            }
            version.setAutoDispatch(dto.getAutoDispatch());
        }
        if (dto.getDispatchDefaultJson() != null) {
            version.setDispatchDefaultJson(JsonSupport.toJson(dto.getDispatchDefaultJson()));
        }
        // 语言配置
        // 默认语言缺省 ZH_CN，支持语言归一化（去重并补入默认语言）
        if (dto.getDefaultLang() != null) {
            SurveyLangEnum.of(dto.getDefaultLang());
            version.setDefaultLang(dto.getDefaultLang());
        }
        if (dto.getDefaultLang() == null && version.getDefaultLang() == null) {
            version.setDefaultLang(SurveyLangEnum.ZH_CN.getCode());
        }
        if (dto.getSupportLangs() != null) {
            version.setSupportLangs(normalizeLangs(dto.getSupportLangs(), version.getDefaultLang()));
        } else if (version.getSupportLangs() == null || version.getSupportLangs().isEmpty()) {
            version.setSupportLangs(new ArrayList<>(List.of(version.getDefaultLang())));
        } else if (!version.getSupportLangs().contains(version.getDefaultLang())) {
            List<Integer> merged = new ArrayList<>(version.getSupportLangs());
            merged.add(version.getDefaultLang());
            version.setSupportLangs(merged);
        }

        // 统一校验版本设置（限制范围/业务标识/语种枚举等）
        validateVersionSettings(version);
        // 语言配置保存前强制校验题目译文完整性
        translationCompletenessChecker.validate(version.getId(), version.getSupportLangs());

        version.setUpdater(LoginHelper.getUserId());
        version.setUpdateTime(new Date());
        surveyVersionMapper.updateById(version);
        return MapstructUtils.convert(version, SurveyVersionDto.class);
    }

    /**
     * 查询问卷全部未删除版本（按版本号倒序）
     */
    @Override
    public List<SurveyVersionDto> listBySurvey(Long surveyId) {
        return surveyVersionMapper.selectList(Wrappers.<SurveyVersion>lambdaQuery()
                .eq(SurveyVersion::getSurveyId, surveyId)
                .ne(SurveyVersion::getStatus, VersionStatusEnum.DELETED.getCode())
                .orderByDesc(SurveyVersion::getVersionNo)
                .orderByDesc(SurveyVersion::getId))
            .stream()
            .map(version -> MapstructUtils.convert(version, SurveyVersionDto.class))
            .collect(Collectors.toList());
    }

    /**
     * 查询版本（未删除），不存在时抛出异常
     */
    @Override
    public SurveyVersionDto getVersion(Long versionId) {
        return MapstructUtils.convert(requireEntity(versionId), SurveyVersionDto.class);
    }

    /**
     * 获取可编辑的版本（仅草稿或已驳回），否则抛出异常
     */
    @Override
    public SurveyVersionDto getEditableVersion(Long versionId) {
        return MapstructUtils.convert(requireEditableEntity(versionId), SurveyVersionDto.class);
    }

    /**
     * 查询问卷最新已审批通过的版本（生效 / 已被替代 / 已下线中版本号最大者）
     */
    @Override
    public SurveyVersionDto findLatestApproved(Long surveyId) {
        if (surveyId == null) {
            return null;
        }
        // 在已审批通过状态集合内按版本号倒序取最新
        SurveyVersion version = surveyVersionMapper.selectOne(Wrappers.<SurveyVersion>lambdaQuery()
            .eq(SurveyVersion::getSurveyId, surveyId)
            .in(SurveyVersion::getStatus, APPROVED_STATUSES)
            .orderByDesc(SurveyVersion::getVersionNo)
            .orderByDesc(SurveyVersion::getId)
            .last("limit 1"), false);
        return MapstructUtils.convert(version, SurveyVersionDto.class);
    }

    /**
     * 批量查询各问卷最新已审批通过的版本（每问卷一条）
     */
    @Override
    public List<SurveyVersionDto> listLatestApprovedBySurveyIds(Collection<Long> surveyIds) {
        if (surveyIds == null || surveyIds.isEmpty()) {
            return List.of();
        }
        List<SurveyVersion> versions = surveyVersionMapper.selectList(Wrappers.<SurveyVersion>lambdaQuery()
            .in(SurveyVersion::getSurveyId, surveyIds)
            .in(SurveyVersion::getStatus, APPROVED_STATUSES)
            .orderByDesc(SurveyVersion::getVersionNo)
            .orderByDesc(SurveyVersion::getId));
        Map<Long, SurveyVersionDto> latestBySurvey = new LinkedHashMap<>();
        // 每问卷保留版本号最大的一条
        for (SurveyVersion version : versions) {
            latestBySurvey.putIfAbsent(version.getSurveyId(), MapstructUtils.convert(version, SurveyVersionDto.class));
        }
        return new ArrayList<>(latestBySurvey.values());
    }

    /**
     * 新建草稿版本行（校验版本设置；状态 / 计数 / 时间由服务端重置）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public SurveyVersionDto createDraft(SurveyVersionDto draft) {
        SurveyVersion version = MapstructUtils.convert(draft, SurveyVersion.class);
        version.setId(null);
        // 服务端重置状态/计数/时间与语言列表
        int defaultLang = draft.getDefaultLang() == null ? SurveyLangEnum.ZH_CN.getCode() : draft.getDefaultLang();
        version.setDefaultLang(defaultLang);
        version.setSupportLangs(normalizeLangs(draft.getSupportLangs(), defaultLang));
        version.setStatus(VersionStatusEnum.DRAFT.getCode());
        version.setQuestionCount(0);
        version.setSubmitCount(0);
        version.setSubmitApprovalTime(null);
        version.setApprovedTime(null);
        // 校验版本设置后落库
        validateVersionSettings(version);
        SurveyAuditHelper.fillCreate(version);
        surveyVersionMapper.insert(version);
        return MapstructUtils.convert(version, SurveyVersionDto.class);
    }

    /**
     * 按源版本重置草稿版本设置（保留草稿 ID / 版本号 / 备注名 / 创建信息）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetDraftSettings(Long draftId, SurveyVersionDto source) {
        SurveyVersion draft = requireEditableEntity(draftId);
        // 保留草稿自身 ID/版本号/备注名/创建信息，其余设置从源版本复制后重置为草稿态
        SurveyVersion sourceEntity = MapstructUtils.convert(source, SurveyVersion.class);
        Long draftIdValue = draft.getId();
        Integer versionNo = draft.getVersionNo();
        String versionName = draft.getVersionName();
        Long creator = draft.getCreator();
        Date createTime = draft.getCreateTime();
        BeanUtils.copyProperties(sourceEntity, draft);
        draft.setId(draftIdValue);
        draft.setVersionNo(versionNo);
        draft.setVersionName(versionName);
        draft.setStatus(VersionStatusEnum.DRAFT.getCode());
        draft.setQuestionCount(0);
        draft.setSubmitCount(0);
        draft.setSubmitApprovalTime(null);
        draft.setApprovedTime(null);
        draft.setCreator(creator);
        draft.setCreateTime(createTime);
        draft.setSupportLangs(source.getSupportLangs() == null ? null : new ArrayList<>(source.getSupportLangs()));
        SurveyAuditHelper.fillUpdate(draft);
        surveyVersionMapper.updateById(draft);
    }

    /**
     * 刷新版本题目数冗余
     */
    @Override
    public void updateQuestionCount(Long versionId, int questionCount) {
        SurveyVersion version = surveyVersionMapper.selectById(versionId);
        if (version == null) {
            return;
        }
        version.setQuestionCount(questionCount);
        SurveyAuditHelper.fillUpdate(version);
        surveyVersionMapper.updateById(version);
    }

    /**
     * 更新版本语言配置（仅草稿/已驳回版本；调用方负责译文完整性校验）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateLangs(Long versionId, Integer defaultLang, List<Integer> supportLangs) {
        SurveyVersion version = requireEditableEntity(versionId);
        // 调用方负责译文完整性校验，此处仅校验版本设置合法性
        version.setDefaultLang(defaultLang);
        version.setSupportLangs(supportLangs == null ? null : new ArrayList<>(supportLangs));
        validateVersionSettings(version);
        SurveyAuditHelper.fillUpdate(version);
        surveyVersionMapper.updateById(version);
    }

    /**
     * 提交审批前的版本设置校验（不含题目 / 逻辑规则）
     */
    @Override
    public void validateSettingsForSubmit(Long versionId) {
        SurveyVersion version = requireEntity(versionId);
        validateVersionSettings(version);
    }

    /**
     * 提交审批：版本置为待审批并记录提审时间
     */
    @Override
    public void markPendingApproval(Long versionId, Date submitTime) {
        SurveyVersion version = requireEntity(versionId);
        version.setStatus(VersionStatusEnum.PENDING_APPROVAL.getCode());
        version.setSubmitApprovalTime(submitTime);
        SurveyAuditHelper.fillUpdate(version);
        surveyVersionMapper.updateById(version);
    }

    /**
     * 审批驳回：待审批版本置为已驳回
     */
    @Override
    public void markRejectedIfPending(Long versionId) {
        SurveyVersion version = versionId == null ? null : surveyVersionMapper.selectById(versionId);
        // 仅待审批版本才置为已驳回
        if (version != null && VersionStatusEnum.PENDING_APPROVAL.getCode().equals(version.getStatus())) {
            version.setStatus(VersionStatusEnum.REJECTED.getCode());
            SurveyAuditHelper.fillUpdate(version);
            surveyVersionMapper.updateById(version);
        }
    }

    /**
     * 撤回审批：待审批版本恢复草稿
     */
    @Override
    public void revertPendingToDraft(Long versionId) {
        SurveyVersion version = versionId == null ? null : surveyVersionMapper.selectById(versionId);
        // 仅待审批版本才恢复草稿
        if (version != null && VersionStatusEnum.PENDING_APPROVAL.getCode().equals(version.getStatus())) {
            version.setStatus(VersionStatusEnum.DRAFT.getCode());
            SurveyAuditHelper.fillUpdate(version);
            surveyVersionMapper.updateById(version);
        }
    }

    /**
     * 审批通过：版本生效并记录生效时间
     */
    @Override
    public void activateVersion(Long versionId, Date approvedTime) {
        SurveyVersion version = requireEntity(versionId);
        // 生效并记录审批通过时间
        version.setStatus(VersionStatusEnum.ACTIVE.getCode());
        version.setApprovedTime(approvedTime);
        SurveyAuditHelper.fillUpdate(version);
        surveyVersionMapper.updateById(version);
    }

    /**
     * 旧生效版本置为已被替代
     */
    @Override
    public void markSuperseded(Long versionId) {
        SurveyVersion version = versionId == null ? null : surveyVersionMapper.selectById(versionId);
        if (version == null) {
            return;
        }
        version.setStatus(VersionStatusEnum.SUPERSEDED.getCode());
        SurveyAuditHelper.fillUpdate(version);
        surveyVersionMapper.updateById(version);
    }

    /**
     * 彻底删除问卷下全部版本行
     */
    @Override
    public void deleteBySurvey(Long surveyId) {
        surveyVersionMapper.delete(Wrappers.<SurveyVersion>lambdaQuery().eq(SurveyVersion::getSurveyId, surveyId));
    }

    /**
     * 获取版本实体（未删除），不存在时抛出异常
     */
    private SurveyVersion requireEntity(Long versionId) {
        if (versionId == null) {
            throw new ServiceException("版本ID不能为空");
        }
        SurveyVersion version = surveyVersionMapper.selectById(versionId);
        if (version == null || VersionStatusEnum.DELETED.getCode().equals(version.getStatus())) {
            throw new ServiceException("版本不存在");
        }
        return version;
    }

    /**
     * 获取可编辑的版本实体（仅草稿或已驳回）
     */
    private SurveyVersion requireEditableEntity(Long versionId) {
        SurveyVersion version = requireEntity(versionId);
        if (!VersionStatusEnum.DRAFT.getCode().equals(version.getStatus())
            && !VersionStatusEnum.REJECTED.getCode().equals(version.getStatus())) {
            throw new ServiceException("仅草稿或已驳回版本可编辑");
        }
        return version;
    }

    /**
     * 校验版本设置（唯一性策略、业务标识、答卷模式等）
     */
    private void validateVersionSettings(SurveyVersion version) {
        // 限制范围与业务标识联动校验
        Integer limitScope = version.getLimitScope();
        if (limitScope == null || limitScope < 1 || limitScope > 4) {
            throw new ServiceException("限制范围非法");
        }
        if (limitScope == 3 && (version.getBizKeyType() == null || version.getBizKeyType() == 0)) {
            throw new ServiceException("按就诊批次限制时必须配置业务标识类型");
        }
        if (version.getBizKeyType() == null || version.getBizKeyType() < 0 || version.getBizKeyType() > 4) {
            throw new ServiceException("业务标识类型非法");
        }
        if (version.getAnswerMode() == null || (version.getAnswerMode() != 1 && version.getAnswerMode() != 2)) {
            throw new ServiceException("答卷模式非法");
        }
        if (version.getOneResponse() == null || (version.getOneResponse() != 0 && version.getOneResponse() != 1)) {
            throw new ServiceException("一人一次设置非法");
        }
        if (version.getAnonymous() == null || (version.getAnonymous() != 0 && version.getAnonymous() != 1)) {
            throw new ServiceException("匿名设置非法");
        }
        SurveyLangEnum.of(version.getDefaultLang());
        // 语言配置：支持语言须为合法枚举、无重复且包含默认语言
        List<Integer> supportLangs = version.getSupportLangs();
        if (supportLangs == null || supportLangs.isEmpty()) {
            supportLangs = new ArrayList<>(List.of(version.getDefaultLang()));
            version.setSupportLangs(supportLangs);
        }
        if (new HashSet<>(supportLangs).size() != supportLangs.size() || !supportLangs.contains(version.getDefaultLang())) {
            throw new ServiceException("语言配置非法（须为合法枚举码且 supportLangs 含 defaultLang）");
        }
        supportLangs.forEach(SurveyLangEnum::of);
    }

    /**
     * 归一化支持语言列表（校验合法性、去重并补齐默认语言）
     */
    private List<Integer> normalizeLangs(List<Integer> supportLangs, Integer defaultLang) {
        // 校验枚举合法性、去重并补齐默认语言
        SurveyLangEnum.of(defaultLang);
        Set<Integer> set = new LinkedHashSet<>();
        if (supportLangs != null) {
            supportLangs.forEach(SurveyLangEnum::of);
            set.addAll(supportLangs);
        }
        set.add(defaultLang);
        return new ArrayList<>(set);
    }

    /**
     * 校验提交后外链地址仅支持 http/https
     */
    private void validateRedirectUrl(String url) {
        if (StringUtils.isBlank(url)) {
            return;
        }
        // 仅允许 http/https 外链
        String lower = url.toLowerCase();
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
            throw new ServiceException("外链地址仅支持 http/https");
        }
    }
}
