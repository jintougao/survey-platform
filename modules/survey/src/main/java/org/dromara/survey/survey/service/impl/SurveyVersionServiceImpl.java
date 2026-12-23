package org.dromara.survey.survey.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.survey.support.utils.JsonSupport;
import org.dromara.survey.support.utils.SurveyAuditHelper;
import org.dromara.survey.survey.domain.Question;
import org.dromara.survey.survey.domain.SurveyInfo;
import org.dromara.survey.survey.domain.SurveyLogicRule;
import org.dromara.survey.survey.domain.SurveyVersion;
import org.dromara.survey.survey.domain.SurveyVersionQuestion;
import org.dromara.survey.survey.domain.enums.LogicRuleTypeEnum;
import org.dromara.survey.survey.domain.enums.QuestionEnableEnum;
import org.dromara.survey.survey.domain.enums.SurveyLangEnum;
import org.dromara.survey.survey.domain.enums.VersionStatusEnum;
import org.dromara.survey.survey.mapper.QuestionMapper;
import org.dromara.survey.survey.mapper.SurveyInfoMapper;
import org.dromara.survey.survey.mapper.SurveyLogicRuleMapper;
import org.dromara.survey.survey.mapper.SurveyVersionMapper;
import org.dromara.survey.survey.mapper.SurveyVersionQuestionMapper;
import org.dromara.survey.survey.service.ISurveyVersionService;
import org.dromara.survey.survey.domain.dto.LogicRuleDto;
import org.dromara.survey.survey.domain.dto.LogicRuleSaveDto;
import org.dromara.survey.survey.domain.dto.SurveyPreviewDto;
import org.dromara.survey.survey.domain.dto.SurveyVersionDto;
import org.dromara.survey.survey.domain.dto.SurveyVersionUpdateDto;
import org.dromara.survey.survey.domain.dto.VersionQuestionDto;
import org.dromara.survey.survey.support.QuestionDefinitionValidator;
import org.dromara.survey.survey.support.QuestionRuleJsonValidator;
import org.dromara.survey.survey.support.TranslationCompletenessChecker;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 问卷版本设置与逻辑规则 Service 实现
 */
@RequiredArgsConstructor
@Service
public class SurveyVersionServiceImpl implements ISurveyVersionService {

    private static final int LAYOUT_MAX_SIZE_KB = 64;
    private static final int MAX_RULES_PER_VERSION = 200;

    private final SurveyVersionMapper surveyVersionMapper;
    private final SurveyInfoMapper surveyInfoMapper;
    private final SurveyVersionQuestionMapper versionQuestionMapper;
    private final SurveyLogicRuleMapper logicRuleMapper;
    private final QuestionMapper questionMapper;
    private final TranslationCompletenessChecker translationCompletenessChecker;

    /**
     * 修改版本设置（仅草稿/已驳回版本可编辑；含语言配置完整性校验）
     *
     * @param dto 版本设置 DTO（id 为版本ID）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(SurveyVersionUpdateDto dto) {
        SurveyVersion version = requireEditableVersion(dto.getId());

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
        if (version.getStartTime() != null && version.getEndTime() != null
            && !version.getStartTime().before(version.getEndTime())) {
            throw new ServiceException("采集开始时间必须早于结束时间");
        }
        if (dto.getLayoutJson() != null) {
            String layout = JsonSupport.toJson(dto.getLayoutJson());
            if (layout != null && layout.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > LAYOUT_MAX_SIZE_KB * 1024L) {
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

        validateVersionSettings(version);
        // 语言配置保存前强制校验题目译文完整性
        translationCompletenessChecker.validate(version.getId(), version.getSupportLangs());

        version.setUpdater(org.dromara.common.satoken.utils.LoginHelper.getUserId());
        version.setUpdateTime(new java.util.Date());
        surveyVersionMapper.updateById(version);

        // 标题为最新标题，同步问卷主表
        if (dto.getTitle() != null) {
            SurveyInfo survey = surveyInfoMapper.selectById(version.getSurveyId());
            if (survey != null) {
                survey.setTitle(version.getTitle());
                SurveyAuditHelper.fillUpdate(survey);
                surveyInfoMapper.updateById(survey);
            }
        }
    }

    /**
     * 查询版本逻辑规则
     *
     * @param versionId 版本ID
     * @return 规则 DTO 列表（按规则类型、ID 升序）
     */
    @Override
    public List<LogicRuleDto> listLogicRules(Long versionId) {
        SurveyVersion version = surveyVersionMapper.selectById(versionId);
        if (version == null || VersionStatusEnum.DELETED.getCode().equals(version.getStatus())) {
            throw new ServiceException("版本不存在");
        }
        return logicRuleMapper.selectList(Wrappers.<SurveyLogicRule>lambdaQuery()
            .eq(SurveyLogicRule::getVersionId, versionId)
            .orderByAsc(SurveyLogicRule::getRuleType)
            .orderByAsc(SurveyLogicRule::getSrcQuestionNo)
            .orderByAsc(SurveyLogicRule::getId))
            .stream()
            .map(this::toLogicRuleDto)
            .collect(Collectors.toList());
    }

    /**
     * 全量保存版本逻辑规则（仅草稿/已驳回版本；配置态冲突校验；同步 logic_flag）
     *
     * @param versionId 版本ID
     * @param rules     规则列表（空列表表示清空）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveLogicRules(Long versionId, List<LogicRuleSaveDto> rules) {
        SurveyVersion version = requireEditableVersion(versionId);
        List<LogicRuleSaveDto> ruleList = rules == null ? List.of() : rules;
        // §5.16 配置态冲突校验（全量校验通过后才落库，校验失败整单回滚）
        RuleBuildResult result = validateAndBuildRules(version, ruleList);

        // 全量替换：物理删除旧规则 + 批量插入
        logicRuleMapper.delete(Wrappers.<SurveyLogicRule>lambdaQuery().eq(SurveyLogicRule::getVersionId, versionId));
        for (SurveyLogicRule entity : result.entities()) {
            logicRuleMapper.insert(entity);
        }
        // 同步关系行 logic_flag（作为源题或目标题出现的版本题目置 1，其余置 0）
        versionQuestionMapper.update(null, Wrappers.<SurveyVersionQuestion>lambdaUpdate()
            .set(SurveyVersionQuestion::getLogicFlag, 0)
            .eq(SurveyVersionQuestion::getVersionId, versionId));
        if (!result.affectedRelationIds().isEmpty()) {
            SurveyVersionQuestion update = new SurveyVersionQuestion();
            update.setLogicFlag(1);
            SurveyAuditHelper.fillUpdate(update);
            versionQuestionMapper.update(update, Wrappers.<SurveyVersionQuestion>lambdaUpdate()
                .eq(SurveyVersionQuestion::getVersionId, versionId)
                .in(SurveyVersionQuestion::getId, result.affectedRelationIds()));
        }
    }

    /**
     * 提交审批前只读校验（《问卷题目架构设计》§5.2 / §5.16）
     * <p>校验版本设置（limit_scope=3 须配置 biz_key_type 等）、题目 rule_json 定义期约束、
     * 以及逻辑规则配置态冲突；不修改数据，不校验译文（译文门禁由提交审批流程单独校验）。</p>
     *
     * @param versionId 版本ID
     */
    @Override
    public void validateForSubmit(Long versionId) {
        if (versionId == null) {
            throw new ServiceException("版本ID不能为空");
        }
        SurveyVersion version = surveyVersionMapper.selectById(versionId);
        if (version == null || VersionStatusEnum.DELETED.getCode().equals(version.getStatus())) {
            throw new ServiceException("版本不存在");
        }
        // §5.2 版本设置校验（limit_scope / biz_key_type / answer_mode / 语言配置）
        validateVersionSettings(version);

        // 加载版本关系行（含停用、排除已删除）与题目内容
        List<SurveyVersionQuestion> relations = versionQuestionMapper.selectList(
            Wrappers.<SurveyVersionQuestion>lambdaQuery()
                .eq(SurveyVersionQuestion::getVersionId, versionId)
                .ne(SurveyVersionQuestion::getEnable, QuestionEnableEnum.DELETED.getCode()));
        Map<Integer, Integer> typeByNo = new HashMap<>();
        if (!relations.isEmpty()) {
            Set<Long> questionIds = relations.stream().map(SurveyVersionQuestion::getQuestionId).collect(Collectors.toSet());
            Map<Long, Question> questionMap = new HashMap<>();
            questionMapper.selectBatchIds(questionIds).forEach(q -> questionMap.put(q.getId(), q));
            for (SurveyVersionQuestion relation : relations) {
                Question question = questionMap.get(relation.getQuestionId());
                if (question != null && question.getQuestionType() != null) {
                    typeByNo.put(relation.getQuestionNo(), question.getQuestionType());
                }
            }
            // §5.10 rule_json 定义期校验：防止保存后题序/题目变更导致 qno.* 引用失效或 visible 含 qno.*
            for (SurveyVersionQuestion relation : relations) {
                QuestionRuleJsonValidator.validate(JsonSupport.parse(relation.getRuleJson()),
                    relation.getQuestionNo(), typeByNo);
            }
        }

        // §5.16 逻辑规则配置态冲突校验（读取已存规则以只读方式重跑保存期同一套校验）
        List<SurveyLogicRule> persisted = logicRuleMapper.selectList(
            Wrappers.<SurveyLogicRule>lambdaQuery().eq(SurveyLogicRule::getVersionId, versionId));
        List<LogicRuleSaveDto> ruleList = new ArrayList<>(persisted.size());
        for (SurveyLogicRule rule : persisted) {
            LogicRuleSaveDto dto = new LogicRuleSaveDto();
            dto.setRuleType(rule.getRuleType());
            dto.setRuleName(rule.getRuleName());
            dto.setSrcQuestionId(rule.getSrcQuestionId());
            dto.setSrcOptionKeys(JsonSupport.toStringList(rule.getSrcOptionKeys()));
            dto.setTargetQuestionId(rule.getTargetQuestionId());
            dto.setJumpEndFlag(rule.getJumpEndFlag());
            ruleList.add(dto);
        }
        validateAndBuildRules(version, ruleList);
    }

    /**
     * §5.16 逻辑规则配置态校验并构建规则实体（保存与提交审批共用）
     */
    private RuleBuildResult validateAndBuildRules(SurveyVersion version, List<LogicRuleSaveDto> ruleList) {
        Long versionId = version.getId();
        if (ruleList.size() > MAX_RULES_PER_VERSION) {
            throw new ServiceException("逻辑规则数量超过上限");
        }

        List<SurveyVersionQuestion> relations = versionQuestionMapper.selectList(
            Wrappers.<SurveyVersionQuestion>lambdaQuery()
                .eq(SurveyVersionQuestion::getVersionId, versionId)
                .ne(SurveyVersionQuestion::getEnable, QuestionEnableEnum.DELETED.getCode()));
        Map<Long, SurveyVersionQuestion> relationMap = new HashMap<>();
        relations.forEach(r -> relationMap.put(r.getId(), r));
        Set<Long> questionIds = relations.stream().map(SurveyVersionQuestion::getQuestionId).collect(Collectors.toSet());
        Map<Long, Question> questionMap = new HashMap<>();
        if (!questionIds.isEmpty()) {
            questionMapper.selectBatchIds(questionIds).forEach(q -> questionMap.put(q.getId(), q));
        }

        Map<Long, Set<String>> optionKeysCache = new HashMap<>();
        Map<Long, Set<String>> usedJumpOptions = new HashMap<>();
        Set<Long> optionRelationTargets = new HashSet<>();
        Set<String> questionRelationSignatures = new HashSet<>();
        List<SurveyLogicRule> entities = new ArrayList<>();
        Map<Long, Long> jumpEdges = new HashMap<>();
        Set<Long> affectedRelationIds = new LinkedHashSet<>();
        int seq = 0;

        for (LogicRuleSaveDto rule : ruleList) {
            seq++;
            if (rule == null) {
                throw new ServiceException("逻辑规则不能为空");
            }
            LogicRuleTypeEnum type = LogicRuleTypeEnum.of(rule.getRuleType());
            SurveyVersionQuestion srcRel = relationMap.get(rule.getSrcQuestionId());
            if (srcRel == null) {
                throw new ServiceException("逻辑规则引用的题目不存在");
            }
            Question srcQuestion = questionMap.get(srcRel.getQuestionId());
            if (srcQuestion == null) {
                throw new ServiceException("逻辑规则引用的题目不存在");
            }
            requireChoiceQuestion(srcQuestion, "逻辑规则的源题必须为选择题");
            Set<String> srcKeys = optionKeysCache.computeIfAbsent(srcQuestion.getId(),
                id -> QuestionDefinitionValidator.optionKeys(JsonSupport.parse(srcQuestion.getOptions())));
            List<String> srcOptionKeys = normalizeOptionKeys(rule.getSrcOptionKeys());
            for (String key : srcOptionKeys) {
                if (!srcKeys.contains(key)) {
                    throw new ServiceException("跳题选项不存在于源题: " + key);
                }
            }

            SurveyVersionQuestion targetRel = null;
            Question targetQuestion = null;
            Integer jumpEndFlag = rule.getJumpEndFlag() == null ? 0 : rule.getJumpEndFlag();

            if (type == LogicRuleTypeEnum.JUMP) {
                if (jumpEndFlag != 0 && jumpEndFlag != 1) {
                    throw new ServiceException("跳题结束标记非法");
                }
                if (srcOptionKeys.isEmpty()) {
                    throw new ServiceException("跳题触发选项不能为空");
                }
                // 同一源题的同一选项只能归属一条跳题
                Set<String> used = usedJumpOptions.computeIfAbsent(srcRel.getId(), id -> new HashSet<>());
                for (String key : srcOptionKeys) {
                    if (!used.add(key)) {
                        throw new ServiceException("同一选项不能配置多条跳题");
                    }
                }
                if (jumpEndFlag == 0) {
                    if (rule.getTargetQuestionId() == null) {
                        throw new ServiceException("跳题目标题目不能为空");
                    }
                    targetRel = relationMap.get(rule.getTargetQuestionId());
                    if (targetRel == null) {
                        throw new ServiceException("逻辑规则引用的题目不存在");
                    }
                    if (targetRel.getQuestionNo() <= srcRel.getQuestionNo()) {
                        throw new ServiceException("跳题目标题目必须在源题之后");
                    }
                    jumpEdges.put(srcRel.getId(), targetRel.getId());
                }
                affectedRelationIds.add(srcRel.getId());
                if (targetRel != null) {
                    affectedRelationIds.add(targetRel.getId());
                }
            } else if (type == LogicRuleTypeEnum.OPTION_RELATION) {
                if (rule.getTargetQuestionId() == null) {
                    throw new ServiceException("选项关联的目标题不能为空");
                }
                targetRel = relationMap.get(rule.getTargetQuestionId());
                if (targetRel == null) {
                    throw new ServiceException("逻辑规则引用的题目不存在");
                }
                targetQuestion = questionMap.get(targetRel.getQuestionId());
                if (targetQuestion == null) {
                    throw new ServiceException("逻辑规则引用的题目不存在");
                }
                requireChoiceQuestion(targetQuestion, "选项关联的目标题必须为选择题");
                if (targetRel.getQuestionNo() <= srcRel.getQuestionNo()) {
                    throw new ServiceException("逻辑规则目标题目必须在源题之后");
                }
                if (!optionRelationTargets.add(targetRel.getId())) {
                    throw new ServiceException("同一目标题只能配置一条选项关联");
                }
                affectedRelationIds.add(srcRel.getId());
                affectedRelationIds.add(targetRel.getId());
            } else {
                // 题目关联
                if (srcOptionKeys.isEmpty()) {
                    throw new ServiceException("题目关联显示条件选项不能为空");
                }
                if (rule.getTargetQuestionId() == null) {
                    throw new ServiceException("题目关联的目标题不能为空");
                }
                targetRel = relationMap.get(rule.getTargetQuestionId());
                if (targetRel == null) {
                    throw new ServiceException("逻辑规则引用的题目不存在");
                }
                if (targetRel.getQuestionNo() <= srcRel.getQuestionNo()) {
                    throw new ServiceException("逻辑规则目标题目必须在源题之后");
                }
                String signature = srcRel.getId() + "|" + String.join(",", sortedKeys(srcOptionKeys)) + "|" + targetRel.getId();
                if (!questionRelationSignatures.add(signature)) {
                    throw new ServiceException("逻辑规则重复配置");
                }
                affectedRelationIds.add(srcRel.getId());
                affectedRelationIds.add(targetRel.getId());
            }

            SurveyLogicRule entity = new SurveyLogicRule();
            entity.setSurveyId(version.getSurveyId());
            entity.setVersionId(versionId);
            entity.setVersionNo(version.getVersionNo());
            entity.setRuleType(type.getCode());
            entity.setRuleName(rule.getRuleName());
            entity.setSrcQuestionId(srcRel.getId());
            entity.setSrcQuestionNo(srcRel.getQuestionNo());
            entity.setSrcOptionKeys(srcOptionKeys.isEmpty() ? null : JsonUtils.toJsonString(srcOptionKeys));
            entity.setTargetQuestionId(targetRel == null ? null : targetRel.getId());
            entity.setTargetQuestionNo(targetRel == null ? null : targetRel.getQuestionNo());
            entity.setJumpEndFlag(type == LogicRuleTypeEnum.JUMP ? jumpEndFlag : 0);
            SurveyAuditHelper.fillCreate(entity);
            entities.add(entity);
        }

        // 跳题边成环校验
        checkJumpCycle(jumpEdges);

        return new RuleBuildResult(entities, affectedRelationIds);
    }

    /** 逻辑规则配置态校验产出：待落库实体 + 需置 logic_flag=1 的版本题目关系行 id */
    private record RuleBuildResult(List<SurveyLogicRule> entities, Set<Long> affectedRelationIds) {
    }

    /**
     * 版本详情（版本设置 + 全部未删除题目 + 逻辑规则；设计器加载/编辑回显）
     *
     * @param versionId 版本ID
     * @return 版本详情 DTO
     */
    @Override
    public SurveyPreviewDto detail(Long versionId) {
        return buildVersionDetail(versionId, true);
    }

    /**
     * 版本只读预览（版本设置 + 启用题目 + 逻辑规则）
     *
     * @param versionId 版本ID
     * @return 预览 DTO
     */
    @Override
    public SurveyPreviewDto preview(Long versionId) {
        return buildVersionDetail(versionId, false);
    }

    /**
     * 版本详情/预览统一构建：includeDisabled=true 含停用题（编辑视图），false 仅启用题（只读预览）
     */
    private SurveyPreviewDto buildVersionDetail(Long versionId, boolean includeDisabled) {
        SurveyVersion version = surveyVersionMapper.selectById(versionId);
        if (version == null || VersionStatusEnum.DELETED.getCode().equals(version.getStatus())) {
            throw new ServiceException("版本不存在");
        }
        SurveyPreviewDto detail = new SurveyPreviewDto();
        detail.setVersion(MapstructUtils.convert(version, SurveyVersionDto.class));
        var query = Wrappers.<SurveyVersionQuestion>lambdaQuery()
            .eq(SurveyVersionQuestion::getVersionId, versionId)
            .orderByAsc(SurveyVersionQuestion::getQuestionNo);
        if (includeDisabled) {
            query.ne(SurveyVersionQuestion::getEnable, QuestionEnableEnum.DELETED.getCode());
        } else {
            query.eq(SurveyVersionQuestion::getEnable, QuestionEnableEnum.ENABLED.getCode());
        }
        List<SurveyVersionQuestion> relations = versionQuestionMapper.selectList(query);
        Map<Long, Question> questionMap = new HashMap<>();
        if (!relations.isEmpty()) {
            Set<Long> ids = new HashSet<>();
            relations.forEach(r -> ids.add(r.getQuestionId()));
            questionMapper.selectBatchIds(ids).forEach(q -> questionMap.put(q.getId(), q));
        }
        List<VersionQuestionDto> questions = new ArrayList<>();
        for (SurveyVersionQuestion relation : relations) {
            Question question = questionMap.get(relation.getQuestionId());
            if (question == null) {
                continue;
            }
            VersionQuestionDto dto = new VersionQuestionDto();
            dto.setRelationId(relation.getId());
            dto.setQuestionId(relation.getQuestionId());
            dto.setQuestionNo(relation.getQuestionNo());
            dto.setQuestionCode(relation.getQuestionCode());
            dto.setRequired(relation.getRequired());
            dto.setRuleJson(relation.getRuleJson());
            dto.setLogicFlag(relation.getLogicFlag());
            dto.setReminderText(relation.getReminderText());
            dto.setRelatedDepts(relation.getRelatedDepts());
            dto.setDeptId(relation.getDeptId());
            dto.setDeptName(relation.getDeptName());
            dto.setSortOrder(relation.getSortOrder());
            dto.setEnable(relation.getEnable());
            dto.setQuestionType(question.getQuestionType());
            dto.setRatingMode(question.getRatingMode());
            dto.setLang(question.getLang());
            dto.setQuestionTitle(question.getQuestionTitle());
            dto.setQuestionText(question.getQuestionText());
            dto.setFillHint(question.getFillHint());
            dto.setOptions(question.getOptions());
            dto.setOptionsSchema(question.getOptionsSchema());
            dto.setTextMaxLength(question.getTextMaxLength());
            dto.setMinValue(question.getMinValue());
            dto.setMaxValue(question.getMaxValue());
            questions.add(dto);
        }
        detail.setQuestions(questions);
        detail.setLogicRules(listLogicRules(versionId));
        return detail;
    }

    /**
     * 逻辑规则实体转 DTO
     */
    private LogicRuleDto toLogicRuleDto(SurveyLogicRule entity) {
        LogicRuleDto dto = new LogicRuleDto();
        dto.setId(entity.getId());
        dto.setSurveyId(entity.getSurveyId());
        dto.setVersionId(entity.getVersionId());
        dto.setVersionNo(entity.getVersionNo());
        dto.setRuleType(entity.getRuleType());
        dto.setRuleName(entity.getRuleName());
        dto.setSrcQuestionId(entity.getSrcQuestionId());
        dto.setSrcQuestionNo(entity.getSrcQuestionNo());
        dto.setSrcOptionKeys(entity.getSrcOptionKeys());
        dto.setTargetQuestionId(entity.getTargetQuestionId());
        dto.setTargetQuestionNo(entity.getTargetQuestionNo());
        dto.setJumpEndFlag(entity.getJumpEndFlag());
        dto.setCreator(entity.getCreator());
        dto.setCreateTime(entity.getCreateTime());
        dto.setUpdater(entity.getUpdater());
        dto.setUpdateTime(entity.getUpdateTime());
        return dto;
    }

    /**
     * 获取可编辑的问卷版本（仅草稿或已驳回）
     */
    private SurveyVersion requireEditableVersion(Long versionId) {
        if (versionId == null) {
            throw new ServiceException("版本ID不能为空");
        }
        SurveyVersion version = surveyVersionMapper.selectById(versionId);
        if (version == null || VersionStatusEnum.DELETED.getCode().equals(version.getStatus())) {
            throw new ServiceException("版本不存在");
        }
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
        String lower = url.toLowerCase();
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
            throw new ServiceException("外链地址仅支持 http/https");
        }
    }

    /**
     * 校验题目为选择题题型（单选/多选/下拉）
     */
    private void requireChoiceQuestion(Question question, String message) {
        int type = question.getQuestionType() == null ? -1 : question.getQuestionType();
        if (type != 0 && type != 1 && type != 4) {
            throw new ServiceException(message);
        }
    }

    /**
     * 归一化选项键列表（去除空值并去重）
     */
    private List<String> normalizeOptionKeys(List<String> keys) {
        if (keys == null) {
            return List.of();
        }
        return keys.stream().filter(StringUtils::isNotBlank).distinct().collect(Collectors.toList());
    }

    /**
     * 对选项键排序，用于规则源选项集合的稳定比较
     */
    private List<String> sortedKeys(List<String> keys) {
        return keys.stream().sorted(Comparator.naturalOrder()).collect(Collectors.toList());
    }

    /**
     * 校验跳题规则不存在循环
     */
    private void checkJumpCycle(Map<Long, Long> edges) {
        // 0=未访问 1=访问中 2=已完成
        Map<Long, Integer> state = new HashMap<>();
        for (Long start : edges.keySet()) {
            if (state.getOrDefault(start, 0) != 0) {
                continue;
            }
            Map<Long, Integer> path = new LinkedHashMap<>();
            Long current = start;
            while (current != null) {
                int st = state.getOrDefault(current, 0);
                if (st == 1) {
                    throw new ServiceException("逻辑规则不能成环");
                }
                if (st == 2) {
                    break;
                }
                state.put(current, 1);
                path.put(current, 1);
                current = edges.get(current);
            }
            path.keySet().forEach(id -> state.put(id, 2));
        }
    }
}
