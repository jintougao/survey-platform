package org.dromara.survey.survey.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.survey.support.utils.JsonSupport;
import org.dromara.survey.support.utils.SurveyAuditHelper;
import org.dromara.survey.survey.domain.Question;
import org.dromara.survey.survey.domain.SurveyInfo;
import org.dromara.survey.survey.domain.SurveyLogicRule;
import org.dromara.survey.survey.domain.SurveyTemplate;
import org.dromara.survey.survey.domain.SurveyTemplateLogicRule;
import org.dromara.survey.survey.domain.SurveyTemplateVersion;
import org.dromara.survey.survey.domain.SurveyTemplateVersionQuestion;
import org.dromara.survey.survey.domain.SurveyText;
import org.dromara.survey.survey.domain.SurveyVersion;
import org.dromara.survey.survey.domain.SurveyVersionQuestion;
import org.dromara.survey.survey.domain.enums.QuestionEnableEnum;
import org.dromara.survey.survey.domain.enums.SurveyLangEnum;
import org.dromara.survey.survey.domain.enums.SurveyStatusEnum;
import org.dromara.survey.survey.domain.enums.VersionStatusEnum;
import org.dromara.survey.survey.mapper.QuestionMapper;
import org.dromara.survey.survey.mapper.SurveyInfoMapper;
import org.dromara.survey.survey.mapper.SurveyLogicRuleMapper;
import org.dromara.survey.survey.mapper.SurveyTemplateLogicRuleMapper;
import org.dromara.survey.survey.mapper.SurveyTemplateMapper;
import org.dromara.survey.survey.mapper.SurveyTemplateVersionMapper;
import org.dromara.survey.survey.mapper.SurveyTemplateVersionQuestionMapper;
import org.dromara.survey.survey.mapper.SurveyTextMapper;
import org.dromara.survey.survey.mapper.SurveyVersionMapper;
import org.dromara.survey.survey.mapper.SurveyVersionQuestionMapper;
import org.dromara.survey.survey.service.ISurveyQuestionService;
import org.dromara.survey.survey.service.ISurveyService;
import org.dromara.survey.survey.service.ISurveyVersionService;
import org.dromara.survey.survey.domain.dto.QuestionSaveDto;
import org.dromara.survey.survey.domain.dto.SurveyCreateResultDto;
import org.dromara.survey.survey.domain.dto.SurveyDetailDto;
import org.dromara.survey.survey.domain.dto.SurveyDto;
import org.dromara.survey.survey.domain.dto.SurveyPreviewDto;
import org.dromara.survey.survey.domain.dto.SurveyQueryDto;
import org.dromara.survey.survey.domain.dto.SurveySaveDto;
import org.dromara.survey.survey.domain.dto.SurveyVersionDto;
import org.dromara.survey.survey.support.QuestionCowSupport;
import org.dromara.survey.survey.support.TranslationCompletenessChecker;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 问卷管理 Service 实现（问卷域）
 */
@RequiredArgsConstructor
@Service
public class SurveyServiceImpl implements ISurveyService {

    private final SurveyInfoMapper baseMapper;
    private final SurveyVersionMapper surveyVersionMapper;
    private final SurveyVersionQuestionMapper versionQuestionMapper;
    private final SurveyLogicRuleMapper logicRuleMapper;
    private final SurveyTextMapper surveyTextMapper;
    private final SurveyTemplateMapper templateMapper;
    private final SurveyTemplateVersionMapper templateVersionMapper;
    private final SurveyTemplateVersionQuestionMapper templateQuestionMapper;
    private final SurveyTemplateLogicRuleMapper templateLogicRuleMapper;
    private final QuestionMapper questionMapper;
    private final QuestionCowSupport cowSupport;
    private final TranslationCompletenessChecker completenessChecker;
    private final ISurveyQuestionService surveyQuestionService;
    private final ISurveyVersionService surveyVersionService;

    /**
     * 分页查询问卷列表
     *
     * @param query     查询条件 DTO
     * @param pageQuery 分页参数
     * @return 问卷分页（元素为 DTO）
     */
    @Override
    public Page<SurveyDto> page(SurveyQueryDto query, PageQuery pageQuery) {
        LambdaQueryWrapper<SurveyInfo> lqw = buildQueryWrapper(query);
        return baseMapper.selectVoPage(pageQuery.build(), lqw);
    }

    /**
     * 查询问卷详情（含当前生效版本摘要）
     *
     * @param id 问卷ID
     * @return 问卷详情 DTO
     */
    @Override
    public SurveyDetailDto detail(Long id) {
        return detail(id, null);
    }

    /**
     * 查询问卷详情（含查看版本与题目、逻辑规则）
     *
     * @param id        问卷ID
     * @param versionId 查看版本ID（可选；缺省取生效版本，否则取最新版本）
     * @return 问卷详情 DTO
     */
    @Override
    public SurveyDetailDto detail(Long id, Long versionId) {
        SurveyDto dto = baseMapper.selectVoById(id);
        if (dto == null || SurveyStatusEnum.DELETED.getCode().equals(dto.getStatus())) {
            throw new ServiceException("问卷不存在");
        }
        SurveyDetailDto detail = MapstructUtils.convert(dto, SurveyDetailDto.class);
        if (dto.getActiveVersionId() != null) {
            detail.setActiveVersion(surveyVersionMapper.selectVoById(dto.getActiveVersionId()));
        }
        SurveyVersion target;
        if (versionId != null) {
            target = surveyVersionMapper.selectById(versionId);
            if (target == null || !id.equals(target.getSurveyId())
                || VersionStatusEnum.DELETED.getCode().equals(target.getStatus())) {
                throw new ServiceException("版本不存在");
            }
        } else if (dto.getActiveVersionId() != null) {
            target = surveyVersionMapper.selectById(dto.getActiveVersionId());
        } else {
            target = surveyVersionMapper.selectOne(Wrappers.<SurveyVersion>lambdaQuery()
                .eq(SurveyVersion::getSurveyId, id)
                .ne(SurveyVersion::getStatus, VersionStatusEnum.DELETED.getCode())
                .orderByDesc(SurveyVersion::getVersionNo)
                .last("limit 1"), false);
        }
        if (target != null) {
            SurveyPreviewDto versionDetail = surveyVersionService.detail(target.getId());
            detail.setVersion(versionDetail.getVersion());
            detail.setQuestions(versionDetail.getQuestions());
            detail.setLogicRules(versionDetail.getLogicRules());
        }
        return detail;
    }

    /**
     * 查询问卷版本列表
     *
     * @param surveyId 问卷ID
     * @return 版本 DTO 列表
     */
    @Override
    public List<SurveyVersionDto> listVersions(Long surveyId) {
        LambdaQueryWrapper<SurveyVersion> lqw = Wrappers.lambdaQuery();
        lqw.eq(SurveyVersion::getSurveyId, surveyId);
        lqw.ne(SurveyVersion::getStatus, VersionStatusEnum.DELETED.getCode());
        lqw.orderByDesc(SurveyVersion::getVersionNo);
        return surveyVersionMapper.selectVoList(lqw);
    }

    /**
     * 新建问卷（自动创建 V1 草稿版本；可选模板快照题目 + 批量初始题目）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public SurveyCreateResultDto create(SurveySaveDto dto) {
        validateSurveySave(dto);
        int defaultLang = dto.getDefaultLang() == null ? SurveyLangEnum.ZH_CN.getCode() : dto.getDefaultLang();
        List<Integer> supportLangs = normalizeSupportLangs(dto.getSupportLangs(), defaultLang);
        TemplateSnapshot templateSnapshot = resolveTemplateSnapshot(dto.getTemplateVersionId());

        SurveyInfo survey = new SurveyInfo();
        applySurveyFields(survey, dto);
        survey.setStatus(SurveyStatusEnum.DRAFT.getCode());
        survey.setLatestVersionNo(1);
        survey.setApprovalRequired(dto.getApprovalRequired() == null ? 1 : dto.getApprovalRequired());
        survey.setSortOrder(dto.getSortOrder() == null ? 0 : dto.getSortOrder());
        survey.setBelongScope(dto.getBelongScope() == null ? 1 : dto.getBelongScope());
        if (templateSnapshot != null) {
            survey.setSourceTemplateId(templateSnapshot.template().getId());
            survey.setSourceTemplateVersionNo(templateSnapshot.version().getVersionNo());
        }
        SurveyAuditHelper.fillCreate(survey);
        baseMapper.insert(survey);

        SurveyVersion version = new SurveyVersion();
        version.setSurveyId(survey.getId());
        version.setVersionNo(1);
        version.setVersionName(dto.getVersionName());
        version.setTitle(dto.getTitle());
        version.setDescription(dto.getDescription());
        version.setCoverImage(dto.getCoverImage());
        version.setStatus(VersionStatusEnum.DRAFT.getCode());
        version.setAnonymous(dto.getAnonymous() == null ? 0 : dto.getAnonymous());
        version.setOneResponse(dto.getOneResponse() == null ? 1 : dto.getOneResponse());
        version.setLimitScope(dto.getLimitScope() == null ? 1 : dto.getLimitScope());
        version.setAnswerMode(dto.getAnswerMode() == null ? 1 : dto.getAnswerMode());
        version.setBizKeyType(dto.getBizKeyType() == null ? 0 : dto.getBizKeyType());
        version.setStartTime(dto.getStartTime());
        version.setEndTime(dto.getEndTime());
        version.setQuestionCount(0);
        version.setSubmitCount(0);
        version.setAnonymityLevel(2);
        version.setTimeMode(1);
        version.setStartMode(1);
        version.setAfterSubmitMode(1);
        version.setRedirectDelaySeconds(3);
        version.setAllowDraft(1);
        version.setAllowViewAfterSubmit(0);
        version.setDailyLimit(0);
        version.setTotalLimit(0);
        version.setMinDurationSeconds(0);
        version.setAutoDispatch(0);
        version.setDefaultLang(defaultLang);
        version.setSupportLangs(supportLangs);
        SurveyAuditHelper.fillCreate(version);
        validateVersionSettings(version);
        surveyVersionMapper.insert(version);

        if (templateSnapshot != null) {
            Map<Long, Long> relationIdMap = copyTemplateQuestions(templateSnapshot, survey.getId(), version);
            copyTemplateLogicRules(templateSnapshot.version().getId(), survey.getId(), version, relationIdMap);
            if (templateSnapshot.version().getLayoutJson() != null) {
                version.setLayoutJson(templateSnapshot.version().getLayoutJson());
            }
        }
        insertInitialQuestions(version, dto.getQuestions());

        long questionCount = versionQuestionMapper.selectCount(Wrappers.<SurveyVersionQuestion>lambdaQuery()
            .eq(SurveyVersionQuestion::getVersionId, version.getId())
            .eq(SurveyVersionQuestion::getEnable, QuestionEnableEnum.ENABLED.getCode()));
        version.setQuestionCount((int) questionCount);
        surveyVersionMapper.updateById(version);
        if (templateSnapshot != null || (dto.getQuestions() != null && !dto.getQuestions().isEmpty())) {
            completenessChecker.validate(version.getId(), version.getSupportLangs());
        }

        SurveyCreateResultDto result = buildCreateResult(survey.getId(), version);
        result.setQuestionCount((int) questionCount);
        if (templateSnapshot != null) {
            result.setSourceTemplateId(templateSnapshot.template().getId());
            result.setSourceTemplateVersionNo(templateSnapshot.version().getVersionNo());
        }
        return result;
    }

    /**
     * 解析并校验模板快照（启用模板 + 启用模板版本 + 可见性；校验模板题目库行存在且启用/可见）
     */
    private TemplateSnapshot resolveTemplateSnapshot(Long templateVersionId) {
        if (templateVersionId == null) {
            return null;
        }
        SurveyTemplateVersion version = templateVersionMapper.selectById(templateVersionId);
        if (version == null || Integer.valueOf(9).equals(version.getStatus())) {
            throw new ServiceException("模板版本不存在");
        }
        if (!Integer.valueOf(1).equals(version.getStatus())) {
            throw new ServiceException("仅可引用已启用的模板版本");
        }
        SurveyTemplate template = templateMapper.selectById(version.getTemplateId());
        if (template == null || Integer.valueOf(9).equals(template.getStatus())
            || Integer.valueOf(2).equals(template.getStatus())) {
            throw new ServiceException("模板已停用或删除");
        }
        Long userId = LoginHelper.getUserId();
        Long userDeptId = LoginHelper.getDeptId();
        boolean permitted = Integer.valueOf(1).equals(template.getIsPublic())
            || (userId != null && userId.equals(template.getCreator()))
            || (userDeptId != null && userDeptId.equals(template.getDeptId()));
        if (!permitted) {
            throw new ServiceException("无权使用该模板");
        }
        List<SurveyTemplateVersionQuestion> templateQuestions = templateQuestionMapper.selectList(
            Wrappers.<SurveyTemplateVersionQuestion>lambdaQuery()
                .eq(SurveyTemplateVersionQuestion::getVersionId, version.getId())
                .eq(SurveyTemplateVersionQuestion::getEnable, QuestionEnableEnum.ENABLED.getCode())
                .orderByAsc(SurveyTemplateVersionQuestion::getSortOrder)
                .orderByAsc(SurveyTemplateVersionQuestion::getQuestionNo));
        if (!templateQuestions.isEmpty()) {
            Set<Long> questionIds = new HashSet<>();
            templateQuestions.forEach(tq -> questionIds.add(tq.getQuestionId()));
            Map<Long, Question> questionMap = new HashMap<>();
            questionMapper.selectBatchIds(questionIds).forEach(q -> questionMap.put(q.getId(), q));
            for (SurveyTemplateVersionQuestion tq : templateQuestions) {
                Question q = questionMap.get(tq.getQuestionId());
                if (q == null || !QuestionEnableEnum.ENABLED.getCode().equals(q.getEnable())) {
                    throw new ServiceException("模板题目不存在或已停用: 第" + tq.getQuestionNo() + "题");
                }
                cowSupport.checkVisible(q);
            }
        }
        return new TemplateSnapshot(template, version, templateQuestions);
    }

    /**
     * 模板快照：复制模板版本题目关系行，并为每道题新建题目库行（重新插入题目表，含译文复制）；
     * 题目级逻辑关系（ruleJson / logicFlag）随关系行一并复制。
     *
     * @return 旧模板题目关系ID → 新问卷版本题目ID 映射（用于模板逻辑规则重映射）
     */
    private Map<Long, Long> copyTemplateQuestions(TemplateSnapshot snapshot, Long surveyId, SurveyVersion version) {
        int defaultNo = 1;
        Map<Long, Long> relationIdMap = new HashMap<>();
        for (SurveyTemplateVersionQuestion tq : snapshot.questions()) {
            // 克隆题目库行：问卷与模板仅通过模板ID（source_template_id）管理，后续问卷增删改题目不影响模板
            Long clonedQuestionId = cowSupport.forkQuestion(tq.getQuestionId());
            SurveyVersionQuestion relation = new SurveyVersionQuestion();
            relation.setSurveyId(surveyId);
            relation.setVersionId(version.getId());
            relation.setVersionNo(version.getVersionNo());
            relation.setQuestionId(clonedQuestionId);
            relation.setQuestionNo(tq.getQuestionNo() != null ? tq.getQuestionNo() : defaultNo);
            relation.setQuestionCode(tq.getQuestionCode());
            relation.setRequired(tq.getRequired());
            relation.setRuleJson(tq.getRuleJson());
            relation.setLogicFlag(tq.getLogicFlag() == null ? 0 : tq.getLogicFlag());
            relation.setReminderText(tq.getReminderText());
            relation.setRelatedDepts(tq.getRelatedDepts());
            relation.setDeptId(tq.getDeptId());
            relation.setDeptName(tq.getDeptName());
            relation.setSortOrder(tq.getSortOrder());
            relation.setEnable(QuestionEnableEnum.ENABLED.getCode());
            SurveyAuditHelper.fillCreate(relation);
            versionQuestionMapper.insert(relation);
            relationIdMap.put(tq.getId(), relation.getId());
            defaultNo++;
        }
        return relationIdMap;
    }

    /**
     * 带出模板逻辑规则（跳题 / 选项关联 / 题目关联），按新旧关系ID重映射写入问卷逻辑规则表
     */
    private void copyTemplateLogicRules(Long templateVersionId, Long surveyId, SurveyVersion version,
                                        Map<Long, Long> relationIdMap) {
        List<SurveyTemplateLogicRule> rules = templateLogicRuleMapper.selectList(
            Wrappers.<SurveyTemplateLogicRule>lambdaQuery()
                .eq(SurveyTemplateLogicRule::getVersionId, templateVersionId)
                .orderByAsc(SurveyTemplateLogicRule::getRuleType)
                .orderByAsc(SurveyTemplateLogicRule::getSrcQuestionNo)
                .orderByAsc(SurveyTemplateLogicRule::getId));
        Set<Long> affected = new HashSet<>();
        for (SurveyTemplateLogicRule rule : rules) {
            Long newSrc = relationIdMap.get(rule.getSrcQuestionId());
            if (newSrc == null) {
                // 模板快照只复制启用题目；规则引用停用/未复制题目的规则跳过，避免整卷无法创建
                continue;
            }
            Long newTarget = null;
            if (rule.getTargetQuestionId() != null) {
                newTarget = relationIdMap.get(rule.getTargetQuestionId());
                if (newTarget == null) {
                    continue;
                }
            }
            affected.add(newSrc);
            if (newTarget != null) {
                affected.add(newTarget);
            }
            SurveyLogicRule copied = new SurveyLogicRule();
            copied.setSurveyId(surveyId);
            copied.setVersionId(version.getId());
            copied.setVersionNo(version.getVersionNo());
            copied.setRuleType(rule.getRuleType());
            copied.setRuleName(rule.getRuleName());
            copied.setSrcQuestionId(newSrc);
            copied.setSrcQuestionNo(rule.getSrcQuestionNo());
            copied.setSrcOptionKeys(rule.getSrcOptionKeys());
            copied.setTargetQuestionId(newTarget);
            copied.setTargetQuestionNo(rule.getTargetQuestionNo());
            copied.setJumpEndFlag(rule.getJumpEndFlag());
            SurveyAuditHelper.fillCreate(copied);
            logicRuleMapper.insert(copied);
        }
        if (!affected.isEmpty()) {
            versionQuestionMapper.update(null, Wrappers.<SurveyVersionQuestion>lambdaUpdate()
                .set(SurveyVersionQuestion::getLogicFlag, 1)
                .eq(SurveyVersionQuestion::getVersionId, version.getId())
                .in(SurveyVersionQuestion::getId, affected));
        }
    }

    /**
     * 批量新增初始题目（模板快照题之后追加；题目间逻辑规则不在创建入参中）
     */
    private void insertInitialQuestions(SurveyVersion version, List<QuestionSaveDto> questions) {
        if (questions == null || questions.isEmpty()) {
            return;
        }
        int maxNo = 0;
        List<SurveyVersionQuestion> existing = versionQuestionMapper.selectList(
            Wrappers.<SurveyVersionQuestion>lambdaQuery()
                .eq(SurveyVersionQuestion::getVersionId, version.getId())
                .ne(SurveyVersionQuestion::getEnable, QuestionEnableEnum.DELETED.getCode()));
        for (SurveyVersionQuestion relation : existing) {
            if (relation.getQuestionNo() != null) {
                maxNo = Math.max(maxNo, relation.getQuestionNo());
            }
        }
        for (int i = 0; i < questions.size(); i++) {
            QuestionSaveDto question = questions.get(i);
            int order = i + 1;
            if (question == null) {
                throw new ServiceException("第" + order + "个初始题目不能为空");
            }
            question.setId(null);
            if (question.getQuestionNo() == null) {
                maxNo += 1;
                question.setQuestionNo(maxNo);
            } else {
                maxNo = Math.max(maxNo, question.getQuestionNo());
            }
            try {
                surveyQuestionService.saveOrUpdate(version.getId(), question);
            } catch (ServiceException e) {
                throw new ServiceException("第" + order + "个初始题目：" + e.getMessage());
            }
        }
    }

    private record TemplateSnapshot(SurveyTemplate template, SurveyTemplateVersion version,
                                    List<SurveyTemplateVersionQuestion> questions) {
    }

    /**
     * 修改问卷基本信息/审批流
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(SurveySaveDto dto) {
        if (dto.getId() == null) {
            throw new ServiceException("问卷ID不能为空");
        }
        SurveyInfo survey = baseMapper.selectById(dto.getId());
        if (survey == null || SurveyStatusEnum.DELETED.getCode().equals(survey.getStatus())) {
            throw new ServiceException("问卷不存在");
        }
        validateSurveySave(dto);
        applySurveyFields(survey, dto);
        if (dto.getApprovalRequired() != null) {
            survey.setApprovalRequired(dto.getApprovalRequired());
        }
        if (dto.getSortOrder() != null) {
            survey.setSortOrder(dto.getSortOrder());
        }
        SurveyAuditHelper.fillUpdate(survey);
        baseMapper.updateById(survey);
    }

    /**
     * 软删问卷（进入回收站）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new ServiceException("问卷ID不能为空");
        }
        for (Long id : ids) {
            SurveyInfo survey = baseMapper.selectById(id);
            if (survey == null || SurveyStatusEnum.DELETED.getCode().equals(survey.getStatus())) {
                continue;
            }
            if (survey.getActiveVersionId() != null) {
                throw new ServiceException("问卷存在生效版本，请先下线，历史答卷需保留");
            }
            if (baseMapper.countAnswers(id) > 0) {
                throw new ServiceException("问卷存在答卷，请先下线，历史答卷需保留");
            }
            if (baseMapper.countPendingApprovals(id) > 0) {
                throw new ServiceException("问卷存在审批中实例，无法删除");
            }
            survey.setStatus(SurveyStatusEnum.DELETED.getCode());
            survey.setDelTime(new java.util.Date());
            survey.setDelBy(LoginHelper.getUserId());
            SurveyAuditHelper.fillUpdate(survey);
            baseMapper.updateById(survey);
        }
    }

    /**
     * 基于任意历史版本创建新草稿版本（版本复制）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public SurveyCreateResultDto createVersion(Long surveyId, Long sourceVersionId) {
        SurveyInfo survey = baseMapper.selectById(surveyId);
        if (survey == null || SurveyStatusEnum.DELETED.getCode().equals(survey.getStatus())) {
            throw new ServiceException("问卷不存在");
        }
        SurveyVersion source;
        if (sourceVersionId != null) {
            source = surveyVersionMapper.selectById(sourceVersionId);
            if (source == null || !surveyId.equals(source.getSurveyId())
                || VersionStatusEnum.DELETED.getCode().equals(source.getStatus())) {
                throw new ServiceException("源版本不存在");
            }
        } else {
            source = surveyVersionMapper.selectOne(Wrappers.<SurveyVersion>lambdaQuery()
                .eq(SurveyVersion::getSurveyId, surveyId)
                .ne(SurveyVersion::getStatus, VersionStatusEnum.DELETED.getCode())
                .orderByDesc(SurveyVersion::getVersionNo)
                .last("limit 1"), false);
        }

        int nextVersionNo = (survey.getLatestVersionNo() == null ? 0 : survey.getLatestVersionNo()) + 1;
        SurveyVersion version = new SurveyVersion();
        if (source != null) {
            BeanUtils.copyProperties(source, version);
        } else {
            version.setTitle(survey.getTitle());
            version.setCoverImage(survey.getCoverImage());
            version.setAnonymous(0);
            version.setOneResponse(1);
            version.setLimitScope(1);
            version.setAnswerMode(1);
            version.setBizKeyType(0);
            version.setAnonymityLevel(2);
            version.setTimeMode(1);
            version.setStartMode(1);
            version.setAfterSubmitMode(1);
            version.setRedirectDelaySeconds(3);
            version.setAllowDraft(1);
            version.setAllowViewAfterSubmit(0);
            version.setDailyLimit(0);
            version.setTotalLimit(0);
            version.setMinDurationSeconds(0);
            version.setAutoDispatch(0);
            version.setDefaultLang(SurveyLangEnum.ZH_CN.getCode());
            version.setSupportLangs(List.of(SurveyLangEnum.ZH_CN.getCode()));
        }
        version.setId(null);
        version.setSurveyId(surveyId);
        version.setSupportLangs(version.getSupportLangs() == null ? null : new ArrayList<>(version.getSupportLangs()));
        version.setVersionNo(nextVersionNo);
        version.setStatus(VersionStatusEnum.DRAFT.getCode());
        version.setQuestionCount(0);
        version.setSubmitCount(0);
        version.setSubmitApprovalTime(null);
        version.setApprovedTime(null);
        SurveyAuditHelper.fillCreate(version);
        surveyVersionMapper.insert(version);

        if (source != null) {
            Map<Long, Long> relationIdMap = copyRelationsAndRules(source, version, surveyId);
            copySurveyTexts(source, version, surveyId, relationIdMap);
        }

        long enabledCount = versionQuestionMapper.selectCount(Wrappers.<SurveyVersionQuestion>lambdaQuery()
            .eq(SurveyVersionQuestion::getVersionId, version.getId())
            .eq(SurveyVersionQuestion::getEnable, QuestionEnableEnum.ENABLED.getCode()));
        version.setQuestionCount((int) enabledCount);
        surveyVersionMapper.updateById(version);

        survey.setLatestVersionNo(nextVersionNo);
        SurveyAuditHelper.fillUpdate(survey);
        baseMapper.updateById(survey);

        return buildCreateResult(surveyId, version);
    }

    /**
     * 复制版本题目关系行与逻辑规则，返回 旧关系ID → 新关系ID 映射
     */
    private Map<Long, Long> copyRelationsAndRules(SurveyVersion source, SurveyVersion target, Long surveyId) {
        List<SurveyVersionQuestion> sourceRelations = versionQuestionMapper.selectList(
            Wrappers.<SurveyVersionQuestion>lambdaQuery()
                .eq(SurveyVersionQuestion::getVersionId, source.getId())
                .ne(SurveyVersionQuestion::getEnable, QuestionEnableEnum.DELETED.getCode())
                .orderByAsc(SurveyVersionQuestion::getSortOrder)
                .orderByAsc(SurveyVersionQuestion::getQuestionNo));
        Map<Long, Long> relationIdMap = new HashMap<>();
        for (SurveyVersionQuestion sourceRel : sourceRelations) {
            SurveyVersionQuestion copied = new SurveyVersionQuestion();
            BeanUtils.copyProperties(sourceRel, copied);
            copied.setId(null);
            copied.setSurveyId(surveyId);
            copied.setVersionId(target.getId());
            copied.setVersionNo(target.getVersionNo());
            SurveyAuditHelper.fillCreate(copied);
            versionQuestionMapper.insert(copied);
            relationIdMap.put(sourceRel.getId(), copied.getId());
        }

        List<SurveyLogicRule> sourceRules = logicRuleMapper.selectList(
            Wrappers.<SurveyLogicRule>lambdaQuery().eq(SurveyLogicRule::getVersionId, source.getId()));
        for (SurveyLogicRule sourceRule : sourceRules) {
            Long newSrc = relationIdMap.get(sourceRule.getSrcQuestionId());
            if (newSrc == null) {
                throw new ServiceException("逻辑规则引用的题目不存在");
            }
            Long newTarget = null;
            if (sourceRule.getTargetQuestionId() != null) {
                newTarget = relationIdMap.get(sourceRule.getTargetQuestionId());
                if (newTarget == null) {
                    throw new ServiceException("逻辑规则引用的题目不存在");
                }
            }
            SurveyLogicRule copied = new SurveyLogicRule();
            BeanUtils.copyProperties(sourceRule, copied);
            copied.setId(null);
            copied.setSurveyId(surveyId);
            copied.setVersionId(target.getId());
            copied.setVersionNo(target.getVersionNo());
            copied.setSrcQuestionId(newSrc);
            copied.setTargetQuestionId(newTarget);
            SurveyAuditHelper.fillCreate(copied);
            logicRuleMapper.insert(copied);
        }
        return relationIdMap;
    }

    /**
     * 深拷贝版本级文案并重映射 biz_id
     */
    private void copySurveyTexts(SurveyVersion source, SurveyVersion target, Long surveyId,
                                 Map<Long, Long> relationIdMap) {
        List<SurveyText> sourceTexts = surveyTextMapper.selectList(
            Wrappers.<SurveyText>lambdaQuery().eq(SurveyText::getVersionId, source.getId()));
        for (SurveyText sourceText : sourceTexts) {
            SurveyText copied = new SurveyText();
            BeanUtils.copyProperties(sourceText, copied);
            copied.setId(null);
            copied.setSurveyId(surveyId);
            copied.setVersionId(target.getId());
            int bizType = sourceText.getBizType() == null ? 0 : sourceText.getBizType();
            if (bizType == 1 || bizType == 2) {
                copied.setBizId(surveyId);
            } else if (bizType == 7 || bizType == 8) {
                copied.setBizId(target.getId());
            } else if (bizType == 6) {
                Long mapped = relationIdMap.get(sourceText.getBizId());
                if (mapped == null) {
                    // biz_type=6 引用的是被删除/不存在的关系行，跳过脏数据
                    continue;
                }
                copied.setBizId(mapped);
            } else {
                continue;
            }
            SurveyAuditHelper.fillCreate(copied);
            surveyTextMapper.insert(copied);
        }
    }

    /**
     * 构造新建问卷/版本结果
     */
    private SurveyCreateResultDto buildCreateResult(Long surveyId, SurveyVersion version) {
        SurveyCreateResultDto result = new SurveyCreateResultDto();
        result.setSurveyId(surveyId);
        result.setVersionId(version.getId());
        result.setVersionNo(version.getVersionNo());
        return result;
    }

    /**
     * 校验问卷保存入参（标题、类型、可见范围）
     */
    private void validateSurveySave(SurveySaveDto dto) {
        if (StringUtils.isBlank(dto.getTitle())) {
            throw new ServiceException("问卷标题不能为空");
        }
        if (dto.getTitle().length() > 200) {
            throw new ServiceException("问卷标题长度不能超过200个字符");
        }
        if (dto.getSurveyType() != null && (dto.getSurveyType() < 1 || dto.getSurveyType() > 6)) {
            throw new ServiceException("问卷类型非法");
        }
        if (dto.getBelongScope() != null && dto.getBelongScope() != 1 && dto.getBelongScope() != 2) {
            throw new ServiceException("问卷可见范围非法");
        }
    }

    /**
     * 归一化支持语言集合（去重、合法性、必须包含默认语言）
     */
    private List<Integer> normalizeSupportLangs(List<Integer> supportLangs, int defaultLang) {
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
     * 校验版本设置（限制范围、业务标识、答卷模式等）
     */
    private void validateVersionSettings(SurveyVersion version) {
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
        if (version.getDefaultLang() == null) {
            version.setDefaultLang(SurveyLangEnum.ZH_CN.getCode());
        }
        SurveyLangEnum.of(version.getDefaultLang());
        if (version.getSupportLangs() == null || version.getSupportLangs().isEmpty()) {
            version.setSupportLangs(List.of(version.getDefaultLang()));
        }
        if (new HashSet<>(version.getSupportLangs()).size() != version.getSupportLangs().size()
            || !version.getSupportLangs().contains(version.getDefaultLang())) {
            throw new ServiceException("语言配置非法（须为合法枚举码且 supportLangs 含 defaultLang）");
        }
        version.getSupportLangs().forEach(SurveyLangEnum::of);
    }

    /**
     * 将保存入参写入问卷实体
     */
    private void applySurveyFields(SurveyInfo survey, SurveySaveDto dto) {
        survey.setTitle(dto.getTitle());
        survey.setCoverImage(dto.getCoverImage());
        survey.setDeptId(dto.getDeptId());
        survey.setDeptName(dto.getDeptName());
        survey.setApprovalFlow(JsonSupport.toJson(dto.getApprovalFlow()));
        survey.setRemarks(dto.getRemarks());
        survey.setSurveyType(dto.getSurveyType());
        if (dto.getBelongScope() != null) {
            survey.setBelongScope(dto.getBelongScope());
        }
    }

    /**
     * 回收站分页（仅已软删且 30 天内）
     */
    @Override
    public Page<SurveyDto> recyclePage(SurveyQueryDto query, PageQuery pageQuery) {
        return baseMapper.selectVoPage(pageQuery.build(), buildRecycleQueryWrapper(query));
    }

    /**
     * 构建回收站查询条件（仅已软删数据）
     */
    private LambdaQueryWrapper<SurveyInfo> buildRecycleQueryWrapper(SurveyQueryDto query) {
        LambdaQueryWrapper<SurveyInfo> lqw = Wrappers.lambdaQuery();
        lqw.eq(SurveyInfo::getStatus, SurveyStatusEnum.DELETED.getCode());
        if (query != null) {
            lqw.like(StringUtils.isNotBlank(query.getTitle()), SurveyInfo::getTitle, query.getTitle());
            lqw.eq(query.getSurveyType() != null, SurveyInfo::getSurveyType, query.getSurveyType());
            lqw.eq(query.getBelongScope() != null, SurveyInfo::getBelongScope, query.getBelongScope());
            lqw.eq(query.getDeptId() != null, SurveyInfo::getDeptId, query.getDeptId());
        }
        lqw.orderByDesc(SurveyInfo::getDelTime);
        return lqw;
    }

    /**
     * 从回收站恢复问卷
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void restore(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        for (Long id : ids) {
            SurveyInfo survey = baseMapper.selectById(id);
            if (survey == null || !SurveyStatusEnum.DELETED.getCode().equals(survey.getStatus())) {
                throw new ServiceException("回收站中不存在该问卷: " + id);
            }
            survey.setStatus(SurveyStatusEnum.DRAFT.getCode());
            survey.setDelTime(null);
            survey.setDelBy(null);
            SurveyAuditHelper.fillUpdate(survey);
            baseMapper.updateById(survey);
        }
    }

    /**
     * 彻底删除回收站问卷（需传问卷名称确认）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void purge(List<Long> ids, String confirmTitle) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        for (Long id : ids) {
            SurveyInfo survey = baseMapper.selectById(id);
            if (survey == null || !SurveyStatusEnum.DELETED.getCode().equals(survey.getStatus())) {
                throw new ServiceException("回收站中不存在该问卷: " + id);
            }
            if (StringUtils.isBlank(confirmTitle) || !confirmTitle.equals(survey.getTitle())) {
                throw new ServiceException("请输入正确的问卷名称确认删除");
            }
            Set<Long> questionIds = new HashSet<>();
            for (SurveyVersionQuestion relation : versionQuestionMapper.selectList(
                Wrappers.<SurveyVersionQuestion>lambdaQuery()
                    .select(SurveyVersionQuestion::getQuestionId)
                    .eq(SurveyVersionQuestion::getSurveyId, id))) {
                if (relation.getQuestionId() != null) {
                    questionIds.add(relation.getQuestionId());
                }
            }
            baseMapper.deleteById(id);
            surveyVersionMapper.delete(Wrappers.<SurveyVersion>lambdaQuery().eq(SurveyVersion::getSurveyId, id));
            versionQuestionMapper.delete(Wrappers.<SurveyVersionQuestion>lambdaQuery().eq(SurveyVersionQuestion::getSurveyId, id));
            logicRuleMapper.delete(Wrappers.<SurveyLogicRule>lambdaQuery().eq(SurveyLogicRule::getSurveyId, id));
            surveyTextMapper.delete(Wrappers.<SurveyText>lambdaQuery().eq(SurveyText::getSurveyId, id));
            cowSupport.deleteUnreferencedQuestions(questionIds);
        }
    }

    /**
     * 构建问卷列表查询条件（默认排除已删除问卷，回收站走独立接口）
     */
    private LambdaQueryWrapper<SurveyInfo> buildQueryWrapper(SurveyQueryDto query) {
        LambdaQueryWrapper<SurveyInfo> lqw = Wrappers.lambdaQuery();
        lqw.ne(SurveyInfo::getStatus, SurveyStatusEnum.DELETED.getCode());
        lqw.like(StringUtils.isNotBlank(query.getTitle()), SurveyInfo::getTitle, query.getTitle());
        lqw.eq(query.getStatus() != null, SurveyInfo::getStatus, query.getStatus());
        lqw.eq(query.getSurveyType() != null, SurveyInfo::getSurveyType, query.getSurveyType());
        lqw.eq(query.getBelongScope() != null, SurveyInfo::getBelongScope, query.getBelongScope());
        lqw.eq(query.getDeptId() != null, SurveyInfo::getDeptId, query.getDeptId());
        lqw.orderByAsc(SurveyInfo::getSortOrder).orderByDesc(SurveyInfo::getCreateTime);
        return lqw;
    }
}
