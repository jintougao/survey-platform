package org.dromara.survey.survey.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.system.service.ISysDeptService;
import org.dromara.survey.support.utils.JsonSupport;
import org.dromara.survey.support.utils.SurveyAuditHelper;
import org.dromara.survey.survey.domain.Question;
import org.dromara.survey.survey.domain.SurveyLogicRule;
import org.dromara.survey.survey.domain.SurveyVersion;
import org.dromara.survey.survey.domain.SurveyVersionQuestion;
import org.dromara.survey.survey.domain.enums.QuestionEnableEnum;
import org.dromara.survey.survey.domain.enums.VersionStatusEnum;
import org.dromara.survey.survey.mapper.QuestionMapper;
import org.dromara.survey.survey.mapper.SurveyLogicRuleMapper;
import org.dromara.survey.survey.mapper.SurveyVersionMapper;
import org.dromara.survey.survey.mapper.SurveyVersionQuestionMapper;
import org.dromara.survey.survey.service.ISurveyQuestionService;
import org.dromara.survey.survey.service.ISurveyVersionService;
import org.dromara.survey.survey.domain.dto.LogicRuleSaveDto;
import org.dromara.survey.survey.domain.dto.QuestionBatchSaveDto;
import org.dromara.survey.survey.domain.dto.QuestionBatchSaveResultDto;
import org.dromara.survey.survey.domain.dto.QuestionSaveDto;
import org.dromara.survey.survey.domain.dto.QuestionSaveResultDto;
import org.dromara.survey.survey.support.QuestionCowSupport;
import org.dromara.survey.survey.support.QuestionDefinitionValidator;
import org.dromara.survey.survey.support.QuestionRuleJsonValidator;
import org.dromara.survey.survey.support.QuestionSaveSupport;
import org.dromara.survey.survey.support.TranslationCompletenessChecker;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 问卷版本题目维护 Service 实现（含题目写时复制）
 */
@RequiredArgsConstructor
@Service
public class SurveyQuestionServiceImpl implements ISurveyQuestionService {

    private final SurveyVersionMapper surveyVersionMapper;
    private final SurveyVersionQuestionMapper versionQuestionMapper;
    private final QuestionMapper questionMapper;
    private final QuestionCowSupport cowSupport;
    private final SurveyLogicRuleMapper logicRuleMapper;
    private final TranslationCompletenessChecker completenessChecker;
    private final ISysDeptService deptService;
    private final QuestionDefinitionValidator questionDefinitionValidator;
    private final ISurveyVersionService surveyVersionService;

    /**
     * 配置问卷题目（保存或更新）：id 为空新增，非空修改/排序
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public QuestionSaveResultDto saveOrUpdate(Long versionId, QuestionSaveDto dto) {
        if (dto == null) {
            throw new ServiceException("题目参数不能为空");
        }
        SurveyVersion version = requireEditableVersion(versionId);
        QuestionSaveResultDto result = dto.getId() == null ? add(version, dto) : update(version, dto);
        syncVersionQuestionCount(versionId);
        return result;
    }

    /**
     * 批量设计问卷题目：同一事务批量新增/修改题目并全量保存版本逻辑规则
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public QuestionBatchSaveResultDto batchSave(Long versionId, QuestionBatchSaveDto dto) {
        if (dto == null) {
            throw new ServiceException("批量保存参数不能为空");
        }
        SurveyVersion version = requireEditableVersion(versionId);
        List<QuestionSaveResultDto> results = new ArrayList<>();
        if (dto.getQuestions() != null) {
            int maxNo = maxQuestionNo(versionId);
            for (QuestionSaveDto question : dto.getQuestions()) {
                if (question != null && question.getQuestionNo() != null) {
                    maxNo = Math.max(maxNo, question.getQuestionNo());
                }
            }
            for (int i = 0; i < dto.getQuestions().size(); i++) {
                QuestionSaveDto question = dto.getQuestions().get(i);
                int order = i + 1;
                if (question == null) {
                    throw new ServiceException("第" + order + "个题目不能为空");
                }
                QuestionSaveResultDto saved;
                if (question.getId() == null) {
                    if (question.getQuestionNo() == null) {
                        maxNo += 1;
                        question.setQuestionNo(maxNo);
                    }
                    saved = add(version, question);
                } else {
                    saved = update(version, question);
                }
                if (saved.getQuestionNo() != null) {
                    maxNo = Math.max(maxNo, saved.getQuestionNo());
                }
                results.add(saved);
            }
            syncVersionQuestionCount(versionId);
        }
        Integer logicRuleCount = null;
        if (dto.getLogicRules() != null) {
            List<LogicRuleSaveDto> resolved = resolveLogicRulesByQuestionNo(versionId, dto.getLogicRules());
            surveyVersionService.saveLogicRules(versionId, resolved);
            logicRuleCount = resolved.size();
        }
        QuestionBatchSaveResultDto result = new QuestionBatchSaveResultDto();
        result.setQuestions(results);
        result.setLogicRuleCount(logicRuleCount);
        return result;
    }

    /**
     * 新增题目：新建题目库行（或引用已有启用题目）并插入版本题目关系行
     *
     * @param versionId 版本ID
     * @param dto       题目内容与卷内配置
     * @return 保存结果（关系行ID / 题目库ID / 题号）
     */
    private QuestionSaveResultDto add(SurveyVersion version, QuestionSaveDto dto) {
        Long versionId = version.getId();
        if (dto.getQuestionNo() == null) {
            throw new ServiceException("题目序号不能为空");
        }
        if (dto.getQuestionNo() < 1) {
            throw new ServiceException("题目序号必须为正整数");
        }
        checkQuestionNoUnique(versionId, dto.getQuestionNo(), null);
        checkQuestionCodeUnique(versionId, dto.getQuestionCode(), null);

        Question question;
        if (dto.getQuestionId() != null) {
            // 直接引用题目库已有题目
            question = questionMapper.selectById(dto.getQuestionId());
            if (question == null || !QuestionEnableEnum.ENABLED.getCode().equals(question.getEnable())) {
                throw new ServiceException("题目不存在或已停用");
            }
            cowSupport.checkVisible(question);
        } else {
            // 新建题目库行
            questionDefinitionValidator.validateAndNormalize(dto);
            validateRelatedDept(dto.getRelatedDeptId());
            question = buildQuestion(dto);
            question.setEnable(QuestionEnableEnum.ENABLED.getCode());
            SurveyAuditHelper.fillCreate(question);
            questionMapper.insert(question);
        }

        Map<Integer, Integer> typeByNo = loadQuestionNoTypeMap(versionId, null);
        QuestionRuleJsonValidator.validate(dto.getRuleJson(), dto.getQuestionNo(), typeByNo);

        SurveyVersionQuestion relation = buildRelation(version, dto, question.getId(), dto.getQuestionNo());
        SurveyAuditHelper.fillCreate(relation);
        versionQuestionMapper.insert(relation);
        // §5.2 直接复用题目库题目：版本语言集合（supportLangs ∪ defaultLang）下须具备完整译文
        if (dto.getQuestionId() != null) {
            Set<Integer> langs = new LinkedHashSet<>();
            if (version.getSupportLangs() != null) {
                langs.addAll(version.getSupportLangs());
            }
            langs.add(version.getDefaultLang() == null ? 0 : version.getDefaultLang());
            completenessChecker.validate(versionId, langs);
        }

        return buildResult(relation.getId(), question.getId(), relation.getQuestionNo());
    }

    /**
     * 修改题目：卷内配置直接更新关系行；题目内容编辑按引用计数原地更新或写时复制
     *
     * @param versionId 版本ID
     * @param dto       题目内容与卷内配置（id 为关系行ID）
     * @return 保存结果（写时复制后 questionId 可能变化）
     */
    private QuestionSaveResultDto update(SurveyVersion version, QuestionSaveDto dto) {
        Long versionId = version.getId();
        if (dto.getId() == null) {
            throw new ServiceException("版本题目ID不能为空");
        }
        SurveyVersionQuestion relation = versionQuestionMapper.selectById(dto.getId());
        if (relation == null || !versionId.equals(relation.getVersionId())
            || QuestionEnableEnum.DELETED.getCode().equals(relation.getEnable())) {
            throw new ServiceException("题目不存在");
        }
        Question existingQuestion = questionMapper.selectById(relation.getQuestionId());
        if (existingQuestion == null) {
            throw new ServiceException("题目内容不存在");
        }

        int finalQuestionNo = dto.getQuestionNo() != null ? dto.getQuestionNo() : relation.getQuestionNo();
        if (finalQuestionNo < 1) {
            throw new ServiceException("题目序号必须为正整数");
        }
        Integer previousQuestionNo = relation.getQuestionNo();
        checkQuestionNoUnique(versionId, finalQuestionNo, relation.getId());
        String finalQuestionCode = dto.getQuestionCode() != null
            ? QuestionSaveSupport.trimToNull(dto.getQuestionCode()) : relation.getQuestionCode();
        checkQuestionCodeUnique(versionId, finalQuestionCode, relation.getId());

        Map<Integer, Integer> typeByNo = loadQuestionNoTypeMap(versionId, relation.getId());
        var effectiveRuleJson = dto.getRuleJson() != null ? dto.getRuleJson() : JsonSupport.parse(relation.getRuleJson());
        QuestionRuleJsonValidator.validate(effectiveRuleJson, finalQuestionNo, typeByNo);

        // ---------- 题目库内容：按需更新 / 写时复制 ----------
        Long finalQuestionId = existingQuestion.getId();
        if (QuestionSaveSupport.hasContentField(dto)) {
            QuestionSaveDto candidate = QuestionSaveSupport.buildCandidate(existingQuestion, dto);
            questionDefinitionValidator.validateAndNormalize(candidate);
            validateRelatedDept(candidate.getRelatedDeptId());
            if (QuestionSaveSupport.isContentChanged(existingQuestion, candidate)) {
                long refCount = cowSupport.countReferences(existingQuestion.getId());
                if (refCount <= 1) {
                    QuestionSaveSupport.applyContent(existingQuestion, candidate);
                    SurveyAuditHelper.fillUpdate(existingQuestion);
                    questionMapper.updateById(existingQuestion);
                } else {
                    // 写时复制：新建题目行（内容/归属/启停/译文整行复制），仅重绑当前版本关系行
                    Long copiedId = cowSupport.forkQuestion(existingQuestion.getId(),
                        q -> QuestionSaveSupport.applyContent(q, candidate));
                    relation.setQuestionId(copiedId);
                    finalQuestionId = copiedId;
                }
            }
        }

        // ---------- 卷内关系配置 ----------
        relation.setQuestionNo(finalQuestionNo);
        relation.setQuestionCode(finalQuestionCode);
        if (dto.getRequired() != null) {
            QuestionSaveSupport.validateBinaryFlag(dto.getRequired(), "必答设置非法");
            relation.setRequired(dto.getRequired());
        }
        if (dto.getRuleJson() != null) {
            relation.setRuleJson(JsonSupport.toJson(dto.getRuleJson()));
        }
        if (dto.getReminderText() != null) {
            if (dto.getReminderText().length() > 500) {
                throw new ServiceException("温馨提醒文案长度不能超过500个字符");
            }
            relation.setReminderText(dto.getReminderText());
        }
        if (dto.getRelatedDepts() != null) {
            relation.setRelatedDepts(JsonSupport.toJson(dto.getRelatedDepts()));
        }
        if (dto.getRelationDeptId() != null) {
            relation.setDeptId(dto.getRelationDeptId());
        }
        if (dto.getRelationDeptName() != null) {
            relation.setDeptName(dto.getRelationDeptName());
        }
        if (dto.getSortOrder() != null) {
            relation.setSortOrder(dto.getSortOrder());
        }
        if (dto.getEnable() != null) {
            if (dto.getEnable() != QuestionEnableEnum.ENABLED.getCode()
                && dto.getEnable() != QuestionEnableEnum.DISABLED.getCode()) {
                throw new ServiceException("题目启用状态非法");
            }
            relation.setEnable(dto.getEnable());
        }
        relation.setQuestionId(finalQuestionId);
        SurveyAuditHelper.fillUpdate(relation);
        versionQuestionMapper.updateById(relation);
        if (!Objects.equals(previousQuestionNo, finalQuestionNo)) {
            syncLogicRuleQuestionNo(versionId, relation.getId(), finalQuestionNo);
        }

        return buildResult(relation.getId(), finalQuestionId, finalQuestionNo);
    }

    /**
     * 删除题目：软删关系行（enable=9），题目库行失去全部有效引用时物理删除（含题目译文）；
     * 同步清理引用该题的逻辑规则与 logic_flag
     *
     * @param versionId 版本ID
     * @param ids       版本题目ID（关系行ID）集合
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long versionId, List<Long> ids) {
        requireEditableVersion(versionId);
        if (ids == null || ids.isEmpty()) {
            throw new ServiceException("题目ID不能为空");
        }
        List<SurveyVersionQuestion> relations = versionQuestionMapper.selectList(
            Wrappers.<SurveyVersionQuestion>lambdaQuery()
                .eq(SurveyVersionQuestion::getVersionId, versionId)
                .in(SurveyVersionQuestion::getId, ids)
                .ne(SurveyVersionQuestion::getEnable, QuestionEnableEnum.DELETED.getCode()));
        if (relations.isEmpty()) {
            return;
        }
        Set<Long> deletedIds = new LinkedHashSet<>();
        Set<Long> deletedQuestionIds = new LinkedHashSet<>();
        for (SurveyVersionQuestion relation : relations) {
            relation.setEnable(QuestionEnableEnum.DELETED.getCode());
            SurveyAuditHelper.fillUpdate(relation);
            versionQuestionMapper.updateById(relation);
            deletedIds.add(relation.getId());
            deletedQuestionIds.add(relation.getQuestionId());
        }
        // 清理引用被删题目的逻辑规则（源题或目标题）
        logicRuleMapper.delete(Wrappers.<SurveyLogicRule>lambdaQuery()
            .eq(SurveyLogicRule::getVersionId, versionId)
            .and(w -> w.in(SurveyLogicRule::getSrcQuestionId, deletedIds)
                .or().in(SurveyLogicRule::getTargetQuestionId, deletedIds)));
        // 重新计算剩余题目的 logic_flag
        refreshLogicFlags(versionId);
        syncVersionQuestionCount(versionId);
        cowSupport.deleteUnreferencedQuestions(deletedQuestionIds);
    }

    /**
     * 当前版本内最大题号（用于批量新增时自动分配题号）
     */
    private int maxQuestionNo(Long versionId) {
        int max = 0;
        List<SurveyVersionQuestion> relations = versionQuestionMapper.selectList(
            Wrappers.<SurveyVersionQuestion>lambdaQuery()
                .eq(SurveyVersionQuestion::getVersionId, versionId)
                .ne(SurveyVersionQuestion::getEnable, QuestionEnableEnum.DELETED.getCode()));
        for (SurveyVersionQuestion relation : relations) {
            if (relation.getQuestionNo() != null) {
                max = Math.max(max, relation.getQuestionNo());
            }
        }
        return max;
    }

    /**
     * 批量保存规则：按 questionNo 解析未传题目ID的新增题目引用
     */
    private List<LogicRuleSaveDto> resolveLogicRulesByQuestionNo(Long versionId, List<LogicRuleSaveDto> rules) {
        List<SurveyVersionQuestion> relations = versionQuestionMapper.selectList(
            Wrappers.<SurveyVersionQuestion>lambdaQuery()
                .eq(SurveyVersionQuestion::getVersionId, versionId)
                .ne(SurveyVersionQuestion::getEnable, QuestionEnableEnum.DELETED.getCode()));
        Map<Integer, Long> idByNo = new HashMap<>();
        for (SurveyVersionQuestion relation : relations) {
            if (relation.getQuestionNo() != null) {
                idByNo.put(relation.getQuestionNo(), relation.getId());
            }
        }
        List<LogicRuleSaveDto> resolved = new ArrayList<>(rules.size());
        for (LogicRuleSaveDto rule : rules) {
            if (rule == null) {
                resolved.add(null);
                continue;
            }
            if (rule.getSrcQuestionId() == null && rule.getSrcQuestionNo() != null) {
                rule.setSrcQuestionId(idByNo.get(rule.getSrcQuestionNo()));
            }
            if (rule.getTargetQuestionId() == null && rule.getTargetQuestionNo() != null) {
                rule.setTargetQuestionId(idByNo.get(rule.getTargetQuestionNo()));
            }
            resolved.add(rule);
        }
        return resolved;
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
     * 校验题目序号在版本内唯一
     */
    private void checkQuestionNoUnique(Long versionId, Integer questionNo, Long excludeId) {
        if (questionNo == null) {
            return;
        }
        long count = versionQuestionMapper.selectCount(Wrappers.<SurveyVersionQuestion>lambdaQuery()
            .eq(SurveyVersionQuestion::getVersionId, versionId)
            .eq(SurveyVersionQuestion::getQuestionNo, questionNo)
            .ne(SurveyVersionQuestion::getEnable, QuestionEnableEnum.DELETED.getCode())
            .ne(excludeId != null, SurveyVersionQuestion::getId, excludeId));
        if (count > 0) {
            throw new ServiceException("题目序号在版本内重复: " + questionNo);
        }
    }

    /**
     * 校验题目码号在版本内唯一且长度合规
     */
    private void checkQuestionCodeUnique(Long versionId, String questionCode, Long excludeId) {
        if (StringUtils.isBlank(questionCode)) {
            return;
        }
        if (questionCode.length() > 32) {
            throw new ServiceException("题目码号长度不能超过32个字符");
        }
        long count = versionQuestionMapper.selectCount(Wrappers.<SurveyVersionQuestion>lambdaQuery()
            .eq(SurveyVersionQuestion::getVersionId, versionId)
            .eq(SurveyVersionQuestion::getQuestionCode, questionCode)
            .ne(SurveyVersionQuestion::getEnable, QuestionEnableEnum.DELETED.getCode())
            .ne(excludeId != null, SurveyVersionQuestion::getId, excludeId));
        if (count > 0) {
            throw new ServiceException("题目码号在版本内重复: " + questionCode);
        }
    }

    /**
     * 加载版本内 questionNo → 题型 映射（用于 rule_json 中 qno.* 校验）
     */
    private Map<Integer, Integer> loadQuestionNoTypeMap(Long versionId, Long excludeRelationId) {
        List<SurveyVersionQuestion> relations = versionQuestionMapper.selectList(
            Wrappers.<SurveyVersionQuestion>lambdaQuery()
                .eq(SurveyVersionQuestion::getVersionId, versionId)
                .ne(SurveyVersionQuestion::getEnable, QuestionEnableEnum.DELETED.getCode())
                .ne(excludeRelationId != null, SurveyVersionQuestion::getId, excludeRelationId));
        Map<Integer, Integer> typeByNo = new HashMap<>();
        if (relations.isEmpty()) {
            return typeByNo;
        }
        Set<Long> qids = new HashSet<>();
        relations.forEach(r -> qids.add(r.getQuestionId()));
        Map<Long, Integer> typeById = new HashMap<>();
        questionMapper.selectBatchIds(qids).forEach(q -> typeById.put(q.getId(), q.getQuestionType()));
        for (SurveyVersionQuestion rel : relations) {
            Integer type = typeById.get(rel.getQuestionId());
            if (type != null) {
                typeByNo.put(rel.getQuestionNo(), type);
            }
        }
        return typeByNo;
    }

    /**
     * 根据保存入参构建题目库实体
     */
    private Question buildQuestion(QuestionSaveDto dto) {
        Question q = new Question();
        QuestionSaveSupport.applyContent(q, dto);
        return q;
    }

    /**
     * 题目库级关联科室校验：非空时须在机构服务中存在（§5.1.4 A #8）
     */
    private void validateRelatedDept(Long relatedDeptId) {
        if (relatedDeptId != null && deptService.selectDeptById(relatedDeptId) == null) {
            throw new ServiceException("关联科室不存在");
        }
    }

    /**
     * 根据保存入参构建版本题目关系行
     */
    private SurveyVersionQuestion buildRelation(SurveyVersion version, QuestionSaveDto dto, Long questionId, Integer questionNo) {
        SurveyVersionQuestion relation = new SurveyVersionQuestion();
        relation.setSurveyId(version.getSurveyId());
        relation.setVersionId(version.getId());
        relation.setVersionNo(version.getVersionNo());
        relation.setQuestionId(questionId);
        relation.setQuestionNo(questionNo);
        relation.setQuestionCode(QuestionSaveSupport.trimToNull(dto.getQuestionCode()));
        int required = dto.getRequired() == null ? 1 : dto.getRequired();
        QuestionSaveSupport.validateBinaryFlag(required, "必答设置非法");
        relation.setRequired(required);
        relation.setRuleJson(JsonSupport.toJson(dto.getRuleJson()));
        relation.setLogicFlag(0);
        if (dto.getReminderText() != null && dto.getReminderText().length() > 500) {
            throw new ServiceException("温馨提醒文案长度不能超过500个字符");
        }
        relation.setReminderText(dto.getReminderText());
        relation.setRelatedDepts(JsonSupport.toJson(dto.getRelatedDepts()));
        relation.setDeptId(dto.getRelationDeptId());
        relation.setDeptName(dto.getRelationDeptName());
        relation.setSortOrder(dto.getSortOrder() == null ? questionNo : dto.getSortOrder());
        int enable = dto.getEnable() == null ? QuestionEnableEnum.ENABLED.getCode() : dto.getEnable();
        if (enable != QuestionEnableEnum.ENABLED.getCode() && enable != QuestionEnableEnum.DISABLED.getCode()) {
            throw new ServiceException("题目启用状态非法");
        }
        relation.setEnable(enable);
        return relation;
    }

    /**
     * 题号变更后同步逻辑规则中的冗余题号快照
     */
    private void syncLogicRuleQuestionNo(Long versionId, Long relationId, int questionNo) {
        logicRuleMapper.update(null, Wrappers.<SurveyLogicRule>lambdaUpdate()
            .set(SurveyLogicRule::getSrcQuestionNo, questionNo)
            .eq(SurveyLogicRule::getVersionId, versionId)
            .eq(SurveyLogicRule::getSrcQuestionId, relationId));
        logicRuleMapper.update(null, Wrappers.<SurveyLogicRule>lambdaUpdate()
            .set(SurveyLogicRule::getTargetQuestionNo, questionNo)
            .eq(SurveyLogicRule::getVersionId, versionId)
            .eq(SurveyLogicRule::getTargetQuestionId, relationId));
    }

    /**
     * 按版本逻辑规则刷新涉及题目的逻辑标识
     */
    private void refreshLogicFlags(Long versionId) {
        versionQuestionMapper.update(null, Wrappers.<SurveyVersionQuestion>lambdaUpdate()
            .set(SurveyVersionQuestion::getLogicFlag, 0)
            .eq(SurveyVersionQuestion::getVersionId, versionId));
        List<SurveyLogicRule> rules = logicRuleMapper.selectList(
            Wrappers.<SurveyLogicRule>lambdaQuery().eq(SurveyLogicRule::getVersionId, versionId));
        Set<Long> affected = new LinkedHashSet<>();
        for (SurveyLogicRule rule : rules) {
            if (rule.getSrcQuestionId() != null) {
                affected.add(rule.getSrcQuestionId());
            }
            if (rule.getTargetQuestionId() != null) {
                affected.add(rule.getTargetQuestionId());
            }
        }
        if (!affected.isEmpty()) {
            versionQuestionMapper.update(null, Wrappers.<SurveyVersionQuestion>lambdaUpdate()
                .set(SurveyVersionQuestion::getLogicFlag, 1)
                .eq(SurveyVersionQuestion::getVersionId, versionId)
                .in(SurveyVersionQuestion::getId, affected));
        }
    }

    /**
     * 同步版本题目数量到版本表
     */
    private void syncVersionQuestionCount(Long versionId) {
        long count = versionQuestionMapper.selectCount(Wrappers.<SurveyVersionQuestion>lambdaQuery()
            .eq(SurveyVersionQuestion::getVersionId, versionId)
            .eq(SurveyVersionQuestion::getEnable, QuestionEnableEnum.ENABLED.getCode()));
        SurveyVersion update = new SurveyVersion();
        update.setId(versionId);
        update.setQuestionCount((int) count);
        update.setUpdater(LoginHelper.getUserId());
        update.setUpdateTime(new Date());
        surveyVersionMapper.updateById(update);
    }

    /**
     * 构造题目保存结果
     */
    private QuestionSaveResultDto buildResult(Long relationId, Long questionId, Integer questionNo) {
        QuestionSaveResultDto result = new QuestionSaveResultDto();
        result.setRelationId(relationId);
        result.setQuestionId(questionId);
        result.setQuestionNo(questionNo);
        return result;
    }

}
