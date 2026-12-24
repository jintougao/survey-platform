package org.dromara.survey.survey.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.system.service.ISysDeptService;
import org.dromara.survey.support.utils.JsonSupport;
import org.dromara.survey.support.utils.SurveyAuditHelper;
import org.dromara.survey.survey.domain.Question;
import org.dromara.survey.survey.domain.SurveyLogicRule;
import org.dromara.survey.survey.domain.SurveyVersionQuestion;
import org.dromara.survey.survey.domain.enums.QuestionEnableEnum;
import org.dromara.survey.survey.mapper.QuestionMapper;
import org.dromara.survey.survey.mapper.SurveyLogicRuleMapper;
import org.dromara.survey.survey.mapper.SurveyVersionQuestionMapper;
import org.dromara.survey.survey.service.ISurveyQuestionService;
import org.dromara.survey.survey.service.ISurveyVersionService;
import org.dromara.survey.survey.domain.dto.LogicRuleDto;
import org.dromara.survey.survey.domain.dto.LogicRuleSaveDto;
import org.dromara.survey.survey.domain.dto.QuestionBatchSaveDto;
import org.dromara.survey.survey.domain.dto.QuestionBatchSaveResultDto;
import org.dromara.survey.survey.domain.dto.QuestionContentDto;
import org.dromara.survey.survey.domain.dto.QuestionSaveDto;
import org.dromara.survey.survey.domain.dto.QuestionSaveResultDto;
import org.dromara.survey.survey.domain.dto.SurveyTemplateLogicRuleDto;
import org.dromara.survey.survey.domain.dto.SurveyTemplateVersionQuestionDto;
import org.dromara.survey.survey.domain.dto.SurveyVersionDto;
import org.dromara.survey.survey.domain.dto.VersionQuestionDto;
import org.dromara.survey.survey.support.LogicRuleDefinitionSupport;
import org.dromara.survey.survey.support.QuestionCowSupport;
import org.dromara.survey.survey.support.QuestionDefinitionValidator;
import org.dromara.survey.survey.support.QuestionRuleJsonValidator;
import org.dromara.survey.survey.support.QuestionSaveSupport;
import org.dromara.survey.survey.support.TranslationCompletenessChecker;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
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
        SurveyVersionDto version = surveyVersionService.getEditableVersion(versionId);
        // id 为空新增，非空修改/排序，最后同步版本题目数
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
        SurveyVersionDto version = surveyVersionService.getEditableVersion(versionId);
        List<QuestionSaveResultDto> results = new ArrayList<>();
        // 批量处理题目：预扫描现有最大题号，新题未传题号时顺延分配
        if (dto.getQuestions() != null) {
            int maxNo = maxQuestionNo(versionId);
            for (QuestionSaveDto question : dto.getQuestions()) {
                if (question != null && question.getQuestionNo() != null) {
                    maxNo = Math.max(maxNo, question.getQuestionNo());
                }
            }
            // 逐题新增或更新，保持入参顺序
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
            // 题目有变更时同步版本题目数
            syncVersionQuestionCount(versionId);
        }
        Integer logicRuleCount = null;
        // 逻辑规则按题号解析题目引用后全量保存
        if (dto.getLogicRules() != null) {
            List<LogicRuleSaveDto> resolved = resolveLogicRulesByQuestionNo(versionId, dto.getLogicRules());
            saveLogicRules(versionId, resolved);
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
     * @param version 版本 DTO
     * @param dto     题目内容与卷内配置
     * @return 保存结果（关系行ID / 题目库ID / 题号）
     */
    private QuestionSaveResultDto add(SurveyVersionDto version, QuestionSaveDto dto) {
        Long versionId = version.getId();
        if (dto.getQuestionNo() == null) {
            throw new ServiceException("题目序号不能为空");
        }
        if (dto.getQuestionNo() < 1) {
            throw new ServiceException("题目序号必须为正整数");
        }
        checkQuestionNoUnique(versionId, dto.getQuestionNo(), null);
        checkQuestionCodeUnique(versionId, dto.getQuestionCode(), null);

        // questionId 非空表示直接复用题目库已有题目，否则新建题目内容
        boolean referenceExisting = dto.getQuestionId() != null;
        Long questionId = resolveQuestionContent(null, dto);

        // 校验 rule_json 中引用的题号与题型是否合法
        Map<Integer, Integer> typeByNo = loadQuestionNoTypeMap(versionId, null);
        QuestionRuleJsonValidator.validate(dto.getRuleJson(), dto.getQuestionNo(), typeByNo);

        // 构建版本题目关系行并落库
        SurveyVersionQuestion relation = buildRelation(version, dto, questionId, dto.getQuestionNo());
        SurveyAuditHelper.fillCreate(relation);
        versionQuestionMapper.insert(relation);
        // §5.2 直接复用题目库题目：版本语言集合（supportLangs ∪ defaultLang）下须具备完整译文
        if (referenceExisting) {
            Set<Integer> langs = new LinkedHashSet<>();
            if (version.getSupportLangs() != null) {
                langs.addAll(version.getSupportLangs());
            }
            langs.add(version.getDefaultLang() == null ? 0 : version.getDefaultLang());
            completenessChecker.validate(versionId, langs);
        }

        return buildResult(relation.getId(), questionId, relation.getQuestionNo());
    }

    /**
     * 修改题目：卷内配置直接更新关系行；题目内容编辑按引用计数原地更新或写时复制
     *
     * @param version 版本 DTO
     * @param dto     题目内容与卷内配置（id 为关系行ID）
     * @return 保存结果（写时复制后 questionId 可能变化）
     */
    private QuestionSaveResultDto update(SurveyVersionDto version, QuestionSaveDto dto) {
        Long versionId = version.getId();
        if (dto.getId() == null) {
            throw new ServiceException("版本题目ID不能为空");
        }
        SurveyVersionQuestion relation = versionQuestionMapper.selectById(dto.getId());
        // 校验关系行存在且属于当前版本、未删除
        if (relation == null || !versionId.equals(relation.getVersionId())
            || QuestionEnableEnum.DELETED.getCode().equals(relation.getEnable())) {
            throw new ServiceException("题目不存在");
        }

        int finalQuestionNo = dto.getQuestionNo() != null ? dto.getQuestionNo() : relation.getQuestionNo();
        if (finalQuestionNo < 1) {
            throw new ServiceException("题目序号必须为正整数");
        }
        Integer previousQuestionNo = relation.getQuestionNo();
        // 题号/码号唯一校验（排除自身）
        checkQuestionNoUnique(versionId, finalQuestionNo, relation.getId());
        String finalQuestionCode = dto.getQuestionCode() != null
            ? QuestionSaveSupport.trimToNull(dto.getQuestionCode()) : relation.getQuestionCode();
        checkQuestionCodeUnique(versionId, finalQuestionCode, relation.getId());

        // rule_json 校验：未传时沿用原配置
        Map<Integer, Integer> typeByNo = loadQuestionNoTypeMap(versionId, relation.getId());
        var effectiveRuleJson = dto.getRuleJson() != null ? dto.getRuleJson() : JsonSupport.parse(relation.getRuleJson());
        QuestionRuleJsonValidator.validate(effectiveRuleJson, finalQuestionNo, typeByNo);

        // ---------- 题目库内容：按需更新 / 写时复制 ----------
        Long finalQuestionId = resolveQuestionContent(relation.getQuestionId(), dto);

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
        // 题号变更后同步逻辑规则中的冗余题号快照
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
        surveyVersionService.getEditableVersion(versionId);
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
        // 仅软删关系行（enable=9），并收集待回收的题目库行 ID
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
        // 回收失去全部有效引用的题目库行及译文
        cowSupport.deleteUnreferencedQuestions(deletedQuestionIds);
    }

    /**
     * 复制源版本题目关系行到目标版本（共享 question_id），返回 旧关系ID → 新关系ID 映射
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<Long, Long> copyVersionRelations(Long sourceVersionId, Long targetVersionId, Long surveyId,
                                                Integer targetVersionNo) {
        // 读取源版本未删除关系行（按排序与题号升序），共享 question_id
        List<SurveyVersionQuestion> sourceRelations = versionQuestionMapper.selectList(
            Wrappers.<SurveyVersionQuestion>lambdaQuery()
                .eq(SurveyVersionQuestion::getVersionId, sourceVersionId)
                .ne(SurveyVersionQuestion::getEnable, QuestionEnableEnum.DELETED.getCode())
                .orderByAsc(SurveyVersionQuestion::getSortOrder)
                .orderByAsc(SurveyVersionQuestion::getQuestionNo));
        Map<Long, Long> relationIdMap = new HashMap<>();
        // 重置主键与归属版本后插入，并记录旧关系ID → 新关系ID 映射
        for (SurveyVersionQuestion sourceRel : sourceRelations) {
            SurveyVersionQuestion copied = new SurveyVersionQuestion();
            org.springframework.beans.BeanUtils.copyProperties(sourceRel, copied);
            copied.setId(null);
            copied.setSurveyId(surveyId);
            copied.setVersionId(targetVersionId);
            copied.setVersionNo(targetVersionNo);
            SurveyAuditHelper.fillCreate(copied);
            versionQuestionMapper.insert(copied);
            relationIdMap.put(sourceRel.getId(), copied.getId());
        }
        return relationIdMap;
    }

    /**
     * 清空版本题目关系行（物理删除），并回收失去引用的题目库行
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void clearVersionRelations(Long versionId) {
        // 先收集题目库 ID，物理删除版本全部关系行后回收孤立题目
        List<Long> questionIds = new ArrayList<>();
        for (SurveyVersionQuestion relation : versionQuestionMapper.selectList(
            Wrappers.<SurveyVersionQuestion>lambdaQuery()
                .select(SurveyVersionQuestion::getQuestionId)
                .eq(SurveyVersionQuestion::getVersionId, versionId))) {
            if (relation.getQuestionId() != null) {
                questionIds.add(relation.getQuestionId());
            }
        }
        versionQuestionMapper.delete(Wrappers.<SurveyVersionQuestion>lambdaQuery()
            .eq(SurveyVersionQuestion::getVersionId, versionId));
        cowSupport.deleteUnreferencedQuestions(questionIds);
    }

    /**
     * 统计版本启用题目数
     */
    @Override
    public long countEnabledQuestions(Long versionId) {
        return versionQuestionMapper.selectCount(Wrappers.<SurveyVersionQuestion>lambdaQuery()
            .eq(SurveyVersionQuestion::getVersionId, versionId)
            .eq(SurveyVersionQuestion::getEnable, QuestionEnableEnum.ENABLED.getCode()));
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
        // 构建 questionNo → 关系行ID 映射，补齐规则入参中缺失的题目引用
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
    private SurveyVersionQuestion buildRelation(SurveyVersionDto version, QuestionSaveDto dto, Long questionId, Integer questionNo) {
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
        // 先全部清零，再按现存逻辑规则涉及题目置 1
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
        long count = countEnabledQuestions(versionId);
        surveyVersionService.updateQuestionCount(versionId, (int) count);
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

    /**
     * 版本题目详情列表（关系行卷内配置 + 题目库内容，按题号升序）
     */
    @Override
    public List<VersionQuestionDto> listVersionQuestions(Long versionId, boolean includeDisabled) {
        surveyVersionService.getVersion(versionId);
        // includeDisabled=true 含停用题（排除已删除），false 仅启用题
        var query = Wrappers.<SurveyVersionQuestion>lambdaQuery()
            .eq(SurveyVersionQuestion::getVersionId, versionId)
            .orderByAsc(SurveyVersionQuestion::getQuestionNo);
        if (includeDisabled) {
            query.ne(SurveyVersionQuestion::getEnable, QuestionEnableEnum.DELETED.getCode());
        } else {
            query.eq(SurveyVersionQuestion::getEnable, QuestionEnableEnum.ENABLED.getCode());
        }
        List<SurveyVersionQuestion> relations = versionQuestionMapper.selectList(query);
        // 批量加载题目库内容后与关系行合并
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
            questions.add(toVersionQuestionDto(relation, question));
        }
        return questions;
    }

    /**
     * 查询指定版本题目（关系行 + 题目库内容）
     */
    @Override
    public VersionQuestionDto findVersionQuestion(Long versionId, Long relationId, boolean onlyEnabled) {
        if (versionId == null || relationId == null) {
            return null;
        }
        SurveyVersionQuestion relation = versionQuestionMapper.selectById(relationId);
        if (relation == null || !versionId.equals(relation.getVersionId())) {
            return null;
        }
        if (onlyEnabled && !QuestionEnableEnum.ENABLED.getCode().equals(relation.getEnable())) {
            // onlyEnabled=true 时停用/删除题目视为不存在
            return null;
        }
        Question question = questionMapper.selectById(relation.getQuestionId());
        if (question == null) {
            throw new ServiceException("题目内容不存在");
        }
        return toVersionQuestionDto(relation, question);
    }

    /**
     * 关系行与题目库内容合并为版本题目 DTO
     */
    private VersionQuestionDto toVersionQuestionDto(SurveyVersionQuestion relation, Question question) {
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
        return dto;
    }

    /**
     * 查询版本逻辑规则（按规则类型、ID 升序）
     */
    @Override
    public List<LogicRuleDto> listLogicRules(Long versionId) {
        surveyVersionService.getVersion(versionId);
        return logicRuleMapper.selectList(Wrappers.<SurveyLogicRule>lambdaQuery()
                .eq(SurveyLogicRule::getVersionId, versionId)
                .orderByAsc(SurveyLogicRule::getRuleType)
                .orderByAsc(SurveyLogicRule::getSrcQuestionNo)
                .orderByAsc(SurveyLogicRule::getId))
            .stream()
            .map(this::toLogicRuleDto)
            .collect(java.util.stream.Collectors.toList());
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
     * 全量保存版本逻辑规则（仅草稿/已驳回版本；配置态冲突校验；同步 logic_flag）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveLogicRules(Long versionId, List<LogicRuleSaveDto> rules) {
        SurveyVersionDto version = surveyVersionService.getEditableVersion(versionId);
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
     * §5.16 逻辑规则配置态校验并构建规则实体（保存与提交审批共用）
     */
    private RuleBuildResult validateAndBuildRules(SurveyVersionDto version, List<LogicRuleSaveDto> ruleList) {
        // 加载版本关系行与题目库内容，复用统一配置态校验并产出待落库实体
        Long versionId = version.getId();
        List<SurveyVersionQuestion> relations = versionQuestionMapper.selectList(
            Wrappers.<SurveyVersionQuestion>lambdaQuery()
                .eq(SurveyVersionQuestion::getVersionId, versionId)
                .ne(SurveyVersionQuestion::getEnable, QuestionEnableEnum.DELETED.getCode()));
        List<LogicRuleDefinitionSupport.RuleRelation> relationViews = relations.stream()
            .map(r -> new LogicRuleDefinitionSupport.RuleRelation(r.getId(), r.getQuestionId(), r.getQuestionNo()))
            .toList();
        Set<Long> questionIds = relations.stream().map(SurveyVersionQuestion::getQuestionId).collect(java.util.stream.Collectors.toSet());
        Map<Long, Question> questionMap = new HashMap<>();
        if (!questionIds.isEmpty()) {
            questionMapper.selectBatchIds(questionIds).forEach(q -> questionMap.put(q.getId(), q));
        }
        LogicRuleDefinitionSupport.ValidationResult validation =
            LogicRuleDefinitionSupport.validate(relationViews, questionMap, ruleList);

        List<SurveyLogicRule> entities = new ArrayList<>(validation.rules().size());
        for (LogicRuleDefinitionSupport.ValidatedRule rule : validation.rules()) {
            SurveyLogicRule entity = new SurveyLogicRule();
            entity.setSurveyId(version.getSurveyId());
            entity.setVersionId(versionId);
            entity.setVersionNo(version.getVersionNo());
            entity.setRuleType(rule.ruleType());
            entity.setRuleName(rule.ruleName());
            entity.setSrcQuestionId(rule.srcQuestionId());
            entity.setSrcQuestionNo(rule.srcQuestionNo());
            entity.setSrcOptionKeys(rule.srcOptionKeys());
            entity.setTargetQuestionId(rule.targetQuestionId());
            entity.setTargetQuestionNo(rule.targetQuestionNo());
            entity.setJumpEndFlag(rule.jumpEndFlag());
            SurveyAuditHelper.fillCreate(entity);
            entities.add(entity);
        }
        return new RuleBuildResult(entities, validation.affectedRelationIds());
    }

    /**
     * 逻辑规则配置态校验产出：待落库实体 + 需置 logic_flag=1 的版本题目关系行 id
     */
    private record RuleBuildResult(List<SurveyLogicRule> entities, Set<Long> affectedRelationIds) {
    }

    /**
     * 复制源版本逻辑规则到目标版本（按新旧关系行ID重映射）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void copyLogicRules(Long sourceVersionId, Long targetVersionId, Long surveyId,
                               Integer targetVersionNo, Map<Long, Long> relationIdMap) {
        List<SurveyLogicRule> sourceRules = logicRuleMapper.selectList(
            Wrappers.<SurveyLogicRule>lambdaQuery().eq(SurveyLogicRule::getVersionId, sourceVersionId));
        // 复制源版本规则并按关系行ID映射重绑题目引用；映射缺失时阻断复制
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
            org.springframework.beans.BeanUtils.copyProperties(sourceRule, copied);
            copied.setId(null);
            copied.setSurveyId(surveyId);
            copied.setVersionId(targetVersionId);
            copied.setVersionNo(targetVersionNo);
            copied.setSrcQuestionId(newSrc);
            copied.setTargetQuestionId(newTarget);
            SurveyAuditHelper.fillCreate(copied);
            logicRuleMapper.insert(copied);
        }
    }

    /**
     * 清空版本逻辑规则并重置 logic_flag
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void clearLogicRules(Long versionId) {
        logicRuleMapper.delete(Wrappers.<SurveyLogicRule>lambdaQuery().eq(SurveyLogicRule::getVersionId, versionId));
        versionQuestionMapper.update(null, Wrappers.<SurveyVersionQuestion>lambdaUpdate()
            .set(SurveyVersionQuestion::getLogicFlag, 0)
            .eq(SurveyVersionQuestion::getVersionId, versionId));
    }

    /**
     * 提交审批前的题目与逻辑规则配置校验（不含版本设置）
     */
    @Override
    public void validateQuestionConfigForSubmit(Long versionId) {
        SurveyVersionDto version = surveyVersionService.getVersion(versionId);
        // 加载版本关系行（含停用、排除已删除）与题目内容
        List<SurveyVersionQuestion> relations = versionQuestionMapper.selectList(
            Wrappers.<SurveyVersionQuestion>lambdaQuery()
                .eq(SurveyVersionQuestion::getVersionId, versionId)
                .ne(SurveyVersionQuestion::getEnable, QuestionEnableEnum.DELETED.getCode()));
        Map<Integer, Integer> typeByNo = new HashMap<>();
        if (!relations.isEmpty()) {
            Set<Long> questionIds = relations.stream().map(SurveyVersionQuestion::getQuestionId).collect(java.util.stream.Collectors.toSet());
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
        // 以只读方式复跑保存期同一套规则校验，确保提交配置有效
        validateAndBuildRules(version, ruleList);
    }

    /**
     * 模板快照题目复制到问卷版本：克隆题目库行 + 插入版本题目关系行
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<Long, Long> copyTemplateQuestions(List<SurveyTemplateVersionQuestionDto> questions, Long surveyId,
                                                 Long targetVersionId, Integer targetVersionNo) {
        int defaultNo = 1;
        Map<Long, Long> relationIdMap = new HashMap<>();
        if (questions == null) {
            return relationIdMap;
        }
        // 逐题克隆题目库行并插入版本关系行（默认启用）
        for (SurveyTemplateVersionQuestionDto tq : questions) {
            // 克隆题目库行：问卷与模板仅通过模板ID（source_template_id）管理，后续问卷增删改题目不影响模板
            Long clonedQuestionId = cowSupport.forkQuestion(tq.getQuestionId());
            SurveyVersionQuestion relation = new SurveyVersionQuestion();
            relation.setSurveyId(surveyId);
            relation.setVersionId(targetVersionId);
            relation.setVersionNo(targetVersionNo);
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
     * 带出模板逻辑规则到问卷版本（按新旧关系行ID重映射）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void copyTemplateLogicRules(List<SurveyTemplateLogicRuleDto> rules, Long surveyId, Long targetVersionId,
                                       Integer targetVersionNo, Map<Long, Long> relationIdMap) {
        if (rules == null || rules.isEmpty()) {
            return;
        }
        Set<Long> affected = new HashSet<>();
        for (SurveyTemplateLogicRuleDto rule : rules) {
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
            copied.setVersionId(targetVersionId);
            copied.setVersionNo(targetVersionNo);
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
        // 统一回写受影响关系行的 logic_flag=1
        if (!affected.isEmpty()) {
            versionQuestionMapper.update(null, Wrappers.<SurveyVersionQuestion>lambdaUpdate()
                .set(SurveyVersionQuestion::getLogicFlag, 1)
                .eq(SurveyVersionQuestion::getVersionId, targetVersionId)
                .in(SurveyVersionQuestion::getId, affected));
        }
    }

    /**
     * 追加初始题目（题号缺省时按版本当前最大题号顺延）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void appendInitialQuestions(Long versionId, List<QuestionSaveDto> questions) {
        if (questions == null || questions.isEmpty()) {
            return;
        }
        // 逐题补全缺省题号并复用单题保存（含全部校验）
        int maxNo = maxQuestionNo(versionId);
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
                saveOrUpdate(versionId, question);
            } catch (ServiceException e) {
                // 补充题序上下文便于定位非法题目
                throw new ServiceException("第" + order + "个初始题目：" + e.getMessage());
            }
        }
    }

    /**
     * 彻底删除问卷下全部版本题目关系行与逻辑规则，并回收失去引用的题目库行
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteBySurvey(Long surveyId) {
        // 收集题目库 IDs 后清除问卷下全部关系行与逻辑规则，最后回收孤立题目
        List<Long> questionIds = new ArrayList<>();
        for (SurveyVersionQuestion relation : versionQuestionMapper.selectList(
            Wrappers.<SurveyVersionQuestion>lambdaQuery()
                .select(SurveyVersionQuestion::getQuestionId)
                .eq(SurveyVersionQuestion::getSurveyId, surveyId))) {
            if (relation.getQuestionId() != null) {
                questionIds.add(relation.getQuestionId());
            }
        }
        versionQuestionMapper.delete(Wrappers.<SurveyVersionQuestion>lambdaQuery()
            .eq(SurveyVersionQuestion::getSurveyId, surveyId));
        logicRuleMapper.delete(Wrappers.<SurveyLogicRule>lambdaQuery().eq(SurveyLogicRule::getSurveyId, surveyId));
        cowSupport.deleteUnreferencedQuestions(questionIds);
    }

    /**
     * 解析并落库题目库内容（新增 / 引用 / 编辑含写时复制），返回最终 question_id
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long resolveQuestionContent(Long existingQuestionId, QuestionSaveDto dto) {
        if (existingQuestionId == null) {
            if (dto.getQuestionId() != null) {
                // 直接引用题目库已有题目
                Question question = questionMapper.selectById(dto.getQuestionId());
                if (question == null || !QuestionEnableEnum.ENABLED.getCode().equals(question.getEnable())) {
                    throw new ServiceException("题目不存在或已停用");
                }
                cowSupport.checkVisible(question);
                return question.getId();
            }
            // 新建题目库行
            questionDefinitionValidator.validateAndNormalize(dto);
            validateRelatedDept(dto.getRelatedDeptId());
            Question question = buildQuestion(dto);
            question.setEnable(QuestionEnableEnum.ENABLED.getCode());
            SurveyAuditHelper.fillCreate(question);
            questionMapper.insert(question);
            return question.getId();
        }
        Question existingQuestion = questionMapper.selectById(existingQuestionId);
        if (existingQuestion == null) {
            throw new ServiceException("题目内容不存在");
        }
        Long finalQuestionId = existingQuestion.getId();
        // 内容字段有变更时：引用计数 ≤1 原地更新，否则写时复制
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
                    finalQuestionId = cowSupport.forkQuestion(existingQuestion.getId(),
                        q -> QuestionSaveSupport.applyContent(q, candidate));
                }
            }
        }
        return finalQuestionId;
    }

    /**
     * 物理删除已失去全部有效引用的题目库行（含题目译文）
     */
    @Override
    public void deleteUnreferencedQuestions(Collection<Long> questionIds) {
        cowSupport.deleteUnreferencedQuestions(questionIds);
    }

    /**
     * 批量查询题目库内容
     */
    @Override
    public Map<Long, QuestionContentDto> getQuestionContents(Collection<Long> questionIds) {
        if (questionIds == null || questionIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, QuestionContentDto> result = new HashMap<>();
        for (Question question : questionMapper.selectBatchIds(questionIds)) {
            QuestionContentDto dto = new QuestionContentDto();
            org.springframework.beans.BeanUtils.copyProperties(question, dto);
            result.put(question.getId(), dto);
        }
        return result;
    }

    /**
     * 校验题目库题目可被模板引用（存在、启用、可见）
     */
    @Override
    public void validateTemplateQuestionReusable(Long questionId, Integer questionNo) {
        Question question = questionId == null ? null : questionMapper.selectById(questionId);
        if (question == null || !QuestionEnableEnum.ENABLED.getCode().equals(question.getEnable())) {
            throw new ServiceException("模板题目不存在或已停用: 第" + questionNo + "题");
        }
        cowSupport.checkVisible(question);
    }

}
