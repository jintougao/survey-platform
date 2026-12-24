package org.dromara.survey.survey.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.survey.support.utils.JsonSupport;
import org.dromara.survey.support.utils.SurveyAuditHelper;
import org.dromara.survey.survey.domain.Question;
import org.dromara.survey.survey.domain.SurveyTemplate;
import org.dromara.survey.survey.domain.SurveyTemplateLogicRule;
import org.dromara.survey.survey.domain.SurveyTemplateVersion;
import org.dromara.survey.survey.domain.SurveyTemplateVersionQuestion;
import org.dromara.survey.survey.domain.enums.QuestionEnableEnum;
import org.dromara.survey.survey.mapper.SurveyTemplateLogicRuleMapper;
import org.dromara.survey.survey.mapper.SurveyTemplateMapper;
import org.dromara.survey.survey.mapper.SurveyTemplateVersionMapper;
import org.dromara.survey.survey.mapper.SurveyTemplateVersionQuestionMapper;
import org.dromara.survey.survey.service.ISurveyQuestionService;
import org.dromara.survey.survey.service.ISurveyTemplateQuestionService;
import org.dromara.survey.survey.domain.dto.LogicRuleDto;
import org.dromara.survey.survey.domain.dto.LogicRuleSaveDto;
import org.dromara.survey.survey.domain.dto.QuestionBatchSaveDto;
import org.dromara.survey.survey.domain.dto.QuestionBatchSaveResultDto;
import org.dromara.survey.survey.domain.dto.QuestionContentDto;
import org.dromara.survey.survey.domain.dto.QuestionSaveDto;
import org.dromara.survey.survey.domain.dto.QuestionSaveResultDto;
import org.dromara.survey.survey.domain.dto.SurveyTemplateVersionDto;
import org.dromara.survey.survey.support.LogicRuleDefinitionSupport;
import org.dromara.survey.survey.support.QuestionRuleJsonValidator;
import org.dromara.survey.survey.support.QuestionSaveSupport;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 模板版本题目与版本设置维护 Service 实现
 * <p>模板题目复用题目库内容（question_id），卷内配置落 survey_template_version_question；
 * 题目内容编辑按写时复制处理，避免影响已引用该题目的问卷/模板。</p>
 */
@Service
@RequiredArgsConstructor
public class SurveyTemplateQuestionServiceImpl implements ISurveyTemplateQuestionService {

    private final SurveyTemplateMapper templateMapper;
    private final SurveyTemplateVersionMapper templateVersionMapper;
    private final SurveyTemplateVersionQuestionMapper templateQuestionMapper;
    private final SurveyTemplateLogicRuleMapper templateLogicRuleMapper;
    private final ISurveyQuestionService questionService;

    /**
     * 配置模板题目（保存或更新）：按模板ID定位启用版本（版本ID可空）；id 为空新增，非空修改/排序
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public QuestionSaveResultDto saveOrUpdate(Long templateId, Long versionId, QuestionSaveDto dto) {
        if (dto == null) {
            throw new ServiceException("题目参数不能为空");
        }
        SurveyTemplateVersion version = resolveEditableVersion(templateId, versionId);
        // id 为空新增，非空修改/排序，最后同步模板题目数
        QuestionSaveResultDto result = dto.getId() == null ? add(version, dto) : update(version, dto);
        syncTemplateQuestionCount(version.getTemplateId(), version.getId());
        return result;
    }

    /**
     * 批量设计模板题目：同一事务内批量新增/修改题目并保存模板逻辑规则
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public QuestionBatchSaveResultDto batchSave(Long templateId, Long versionId, QuestionBatchSaveDto dto) {
        if (dto == null) {
            throw new ServiceException("批量保存参数不能为空");
        }
        SurveyTemplateVersion version = resolveEditableVersion(templateId, versionId);
        Long vid = version.getId();
        List<QuestionSaveResultDto> results = new ArrayList<>();
        // 批量处理题目：预扫描现有最大题号，新题未传题号时顺延分配
        if (dto.getQuestions() != null) {
            int maxNo = maxQuestionNo(vid);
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
            // 题目有变更时同步模板题目数
            syncTemplateQuestionCount(version.getTemplateId(), vid);
        }
        Integer logicRuleCount = null;
        // 逻辑规则按题号解析后全量保存
        if (dto.getLogicRules() != null) {
            List<LogicRuleSaveDto> resolved = resolveLogicRulesByQuestionNo(vid, dto.getLogicRules());
            saveLogicRulesInternal(version, resolved);
            logicRuleCount = resolved.size();
        }
        QuestionBatchSaveResultDto result = new QuestionBatchSaveResultDto();
        result.setQuestions(results);
        result.setLogicRuleCount(logicRuleCount);
        return result;
    }

    /**
     * 模板题目新增：新建题目库行或引用已有启用可见题目，并插入模板版本题目关系行
     */
    private QuestionSaveResultDto add(SurveyTemplateVersion version, QuestionSaveDto dto) {
        Long versionId = version.getId();
        // 校验题号必填为正整数且版本内唯一
        if (dto == null || dto.getQuestionNo() == null || dto.getQuestionNo() < 1) {
            throw new ServiceException("题目序号必须为正整数");
        }
        checkQuestionNoUnique(versionId, dto.getQuestionNo(), null);
        checkQuestionCodeUnique(versionId, dto.getQuestionCode(), null);

        // 复用问卷域题目内容解析（新建或引用题目库）
        Long questionId = questionService.resolveQuestionContent(null, dto);

        // 校验 rule_json 中引用的题号与题型是否合法
        Map<Integer, Integer> typeByNo = loadQuestionNoTypeMap(versionId, null);
        QuestionRuleJsonValidator.validate(dto.getRuleJson(), dto.getQuestionNo(), typeByNo);

        // 构建模板版本题目关系行并落库
        SurveyTemplateVersionQuestion relation = buildRelation(version, dto, questionId, dto.getQuestionNo());
        SurveyAuditHelper.fillCreate(relation);
        templateQuestionMapper.insert(relation);
        return buildResult(relation.getId(), questionId, relation.getQuestionNo());
    }

    /**
     * 模板题目修改/排序：卷内配置改关系行；题目内容编辑按写时复制
     */
    private QuestionSaveResultDto update(SurveyTemplateVersion version, QuestionSaveDto dto) {
        Long versionId = version.getId();
        if (dto == null || dto.getId() == null) {
            throw new ServiceException("模板题目ID不能为空");
        }
        SurveyTemplateVersionQuestion relation = templateQuestionMapper.selectById(dto.getId());
        // 校验关系行存在且属于当前版本、未删除
        if (relation == null || !versionId.equals(relation.getVersionId())
            || QuestionEnableEnum.DELETED.getCode().equals(relation.getEnable())) {
            throw new ServiceException("模板题目不存在");
        }
        Integer rawQuestionNo = dto.getQuestionNo() != null ? dto.getQuestionNo() : relation.getQuestionNo();
        if (rawQuestionNo == null || rawQuestionNo < 1) {
            throw new ServiceException("题目序号必须为正整数");
        }
        int finalQuestionNo = rawQuestionNo;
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
        Long finalQuestionId = questionService.resolveQuestionContent(relation.getQuestionId(), dto);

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
        templateQuestionMapper.updateById(relation);
        // 题号变更后同步模板逻辑规则中的冗余题号快照
        if (!Objects.equals(previousQuestionNo, finalQuestionNo)) {
            syncLogicRuleQuestionNo(versionId, relation.getId(), finalQuestionNo);
        }
        return buildResult(relation.getId(), finalQuestionId, finalQuestionNo);
    }

    /**
     * 模板题目删除：软删关系行（enable=9），题目库行失去全部有效引用时物理删除（含题目译文）；
     * 同步清理引用该题的模板逻辑规则
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long templateId, Long versionId, List<Long> ids) {
        SurveyTemplateVersion version = resolveEditableVersion(templateId, versionId);
        if (ids == null || ids.isEmpty()) {
            throw new ServiceException("题目ID不能为空");
        }
        Long vid = version.getId();
        // 仅软删关系行（enable=9），并收集待回收的题目库行 ID
        List<SurveyTemplateVersionQuestion> relations = templateQuestionMapper.selectList(
            Wrappers.<SurveyTemplateVersionQuestion>lambdaQuery()
                .eq(SurveyTemplateVersionQuestion::getVersionId, vid)
                .in(SurveyTemplateVersionQuestion::getId, ids)
                .ne(SurveyTemplateVersionQuestion::getEnable, QuestionEnableEnum.DELETED.getCode()));
        Set<Long> deletedIds = new LinkedHashSet<>();
        Set<Long> deletedQuestionIds = new LinkedHashSet<>();
        for (SurveyTemplateVersionQuestion relation : relations) {
            relation.setEnable(QuestionEnableEnum.DELETED.getCode());
            SurveyAuditHelper.fillUpdate(relation);
            templateQuestionMapper.updateById(relation);
            deletedIds.add(relation.getId());
            deletedQuestionIds.add(relation.getQuestionId());
        }
        if (!deletedIds.isEmpty()) {
            // 清理引用被删题目的模板规则并刷新 logic_flag
            templateLogicRuleMapper.delete(Wrappers.<SurveyTemplateLogicRule>lambdaQuery()
                .eq(SurveyTemplateLogicRule::getVersionId, vid)
                .and(w -> w.in(SurveyTemplateLogicRule::getSrcQuestionId, deletedIds)
                    .or().in(SurveyTemplateLogicRule::getTargetQuestionId, deletedIds)));
            refreshTemplateLogicFlags(vid);
        }
        syncTemplateQuestionCount(version.getTemplateId(), vid);
        // 回收失去全部引用的题目库行及译文
        questionService.deleteUnreferencedQuestions(deletedQuestionIds);
    }

    /**
     * 查询模板版本逻辑规则（按规则类型、题号、ID 升序）
     */
    @Override
    public List<LogicRuleDto> listLogicRules(Long versionId) {
        // 排除已删除模板版本
        SurveyTemplateVersion version = templateVersionMapper.selectById(versionId);
        if (version == null || Integer.valueOf(9).equals(version.getStatus())) {
            throw new ServiceException("模板版本不存在");
        }
        List<LogicRuleDto> result = new ArrayList<>();
        for (SurveyTemplateLogicRule entity : templateLogicRuleMapper.selectList(
            Wrappers.<SurveyTemplateLogicRule>lambdaQuery()
                .eq(SurveyTemplateLogicRule::getVersionId, versionId)
                .orderByAsc(SurveyTemplateLogicRule::getRuleType)
                .orderByAsc(SurveyTemplateLogicRule::getSrcQuestionNo)
                .orderByAsc(SurveyTemplateLogicRule::getId))) {
            result.add(toLogicRuleDto(entity));
        }
        return result;
    }

    /**
     * 全量保存模板版本逻辑规则（仅草稿/启用中的模板版本可编辑）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveLogicRules(Long versionId, List<LogicRuleSaveDto> rules) {
        SurveyTemplateVersion version = requireEditableVersion(versionId);
        saveLogicRulesInternal(version, rules);
    }

    /**
     * 全量保存模板逻辑规则内部实现：校验构建实体后全量替换并刷新 logic_flag
     */
    private void saveLogicRulesInternal(SurveyTemplateVersion version, List<LogicRuleSaveDto> rules) {
        Long versionId = version.getId();
        List<LogicRuleSaveDto> ruleList = rules == null ? List.of() : rules;
        // 全量校验通过后才落库，失败整单回滚
        TemplateRuleBuildResult result = validateAndBuildTemplateRules(version, ruleList);
        // 全量替换：物理删除旧规则 + 批量插入
        templateLogicRuleMapper.delete(Wrappers.<SurveyTemplateLogicRule>lambdaQuery()
            .eq(SurveyTemplateLogicRule::getVersionId, versionId));
        for (SurveyTemplateLogicRule entity : result.entities()) {
            templateLogicRuleMapper.insert(entity);
        }
        refreshTemplateLogicFlags(versionId);
    }

    /**
     * 修改模板版本设置（草稿或启用中；含默认作答设置与 layoutJson）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateVersionSettings(Long templateId, Long versionId, SurveyTemplateVersionDto dto) {
        SurveyTemplateVersion version = resolveEditableVersion(templateId, versionId);
        if (dto == null) {
            throw new ServiceException("版本设置不能为空");
        }
        // 逐项校验并覆盖可编辑设置，未传字段保持不变
        if (dto.getAnonymous() != null) {
            QuestionSaveSupport.validateBinaryFlag(dto.getAnonymous(), "默认匿名设置非法");
            version.setAnonymous(dto.getAnonymous());
        }
        if (dto.getOneResponse() != null) {
            QuestionSaveSupport.validateBinaryFlag(dto.getOneResponse(), "一人一次设置非法");
            version.setOneResponse(dto.getOneResponse());
        }
        if (dto.getLimitScope() != null) {
            if (dto.getLimitScope() < 1 || dto.getLimitScope() > 4) {
                throw new ServiceException("限制范围非法");
            }
            version.setLimitScope(dto.getLimitScope());
        }
        if (dto.getAnswerMode() != null) {
            if (dto.getAnswerMode() != 1 && dto.getAnswerMode() != 2) {
                throw new ServiceException("作答模式非法");
            }
            version.setAnswerMode(dto.getAnswerMode());
        }
        if (dto.getBizKeyType() != null) {
            if (dto.getBizKeyType() < 0 || dto.getBizKeyType() > 4) {
                throw new ServiceException("业务标识类型非法");
            }
            version.setBizKeyType(dto.getBizKeyType());
        }
        // §5.2 版本设置校验：按就诊批次限制（limit_scope=3）必须有业务标识类型
        if (Integer.valueOf(3).equals(version.getLimitScope())
            && (version.getBizKeyType() == null || version.getBizKeyType() == 0)) {
            throw new ServiceException("按就诊批次限制时必须配置业务标识类型");
        }
        // 同步模板版本布局与标题/备注名
        if (dto.getLayoutJson() != null) {
            version.setLayoutJson(dto.getLayoutJson());
        }
        if (dto.getTitle() != null) {
            version.setTitle(dto.getTitle());
        }
        if (dto.getVersionName() != null) {
            version.setVersionName(dto.getVersionName());
        }
        SurveyAuditHelper.fillUpdate(version);
        templateVersionMapper.updateById(version);
    }

    /**
     * 按模板ID（+可选版本ID）解析可编辑的模板版本；不传 versionId 时取模板当前启用版本
     */
    private SurveyTemplateVersion resolveEditableVersion(Long templateId, Long versionId) {
        // 模板须存在且未删除，目标版本需归属当前模板
        SurveyTemplate template = templateId == null ? null : templateMapper.selectById(templateId);
        if (template == null || Integer.valueOf(9).equals(template.getStatus())) {
            throw new ServiceException("模板不存在");
        }
        Long targetVersionId = versionId != null ? versionId : template.getActiveVersionId();
        if (targetVersionId == null) {
            throw new ServiceException("模板版本不存在");
        }
        SurveyTemplateVersion version = requireEditableVersion(targetVersionId);
        if (!template.getId().equals(version.getTemplateId())) {
            throw new ServiceException("模板版本不存在");
        }
        return version;
    }

    /**
     * 当前版本内最大题号（用于批量新增时自动分配题号）
     */
    private int maxQuestionNo(Long versionId) {
        int max = 0;
        List<SurveyTemplateVersionQuestion> relations = templateQuestionMapper.selectList(
            Wrappers.<SurveyTemplateVersionQuestion>lambdaQuery()
                .eq(SurveyTemplateVersionQuestion::getVersionId, versionId)
                .ne(SurveyTemplateVersionQuestion::getEnable, QuestionEnableEnum.DELETED.getCode()));
        for (SurveyTemplateVersionQuestion relation : relations) {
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
        List<SurveyTemplateVersionQuestion> relations = templateQuestionMapper.selectList(
            Wrappers.<SurveyTemplateVersionQuestion>lambdaQuery()
                .eq(SurveyTemplateVersionQuestion::getVersionId, versionId)
                .ne(SurveyTemplateVersionQuestion::getEnable, QuestionEnableEnum.DELETED.getCode()));
        Map<Integer, Long> idByNo = new HashMap<>();
        for (SurveyTemplateVersionQuestion relation : relations) {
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
     * 题号变更后同步模板逻辑规则中的冗余题号快照
     */
    private void syncLogicRuleQuestionNo(Long versionId, Long relationId, int questionNo) {
        templateLogicRuleMapper.update(null, Wrappers.<SurveyTemplateLogicRule>lambdaUpdate()
            .set(SurveyTemplateLogicRule::getSrcQuestionNo, questionNo)
            .eq(SurveyTemplateLogicRule::getVersionId, versionId)
            .eq(SurveyTemplateLogicRule::getSrcQuestionId, relationId));
        templateLogicRuleMapper.update(null, Wrappers.<SurveyTemplateLogicRule>lambdaUpdate()
            .set(SurveyTemplateLogicRule::getTargetQuestionNo, questionNo)
            .eq(SurveyTemplateLogicRule::getVersionId, versionId)
            .eq(SurveyTemplateLogicRule::getTargetQuestionId, relationId));
    }

    /**
     * 按模板逻辑规则刷新涉及题目的 logic_flag
     */
    private void refreshTemplateLogicFlags(Long versionId) {
        // 先全部清零，再按现存规则涉及题目置 1
        templateQuestionMapper.update(null, Wrappers.<SurveyTemplateVersionQuestion>lambdaUpdate()
            .set(SurveyTemplateVersionQuestion::getLogicFlag, 0)
            .eq(SurveyTemplateVersionQuestion::getVersionId, versionId));
        List<SurveyTemplateLogicRule> rules = templateLogicRuleMapper.selectList(
            Wrappers.<SurveyTemplateLogicRule>lambdaQuery().eq(SurveyTemplateLogicRule::getVersionId, versionId));
        Set<Long> affected = new LinkedHashSet<>();
        for (SurveyTemplateLogicRule rule : rules) {
            if (rule.getSrcQuestionId() != null) {
                affected.add(rule.getSrcQuestionId());
            }
            if (rule.getTargetQuestionId() != null) {
                affected.add(rule.getTargetQuestionId());
            }
        }
        if (!affected.isEmpty()) {
            SurveyTemplateVersionQuestion update = new SurveyTemplateVersionQuestion();
            update.setLogicFlag(1);
            SurveyAuditHelper.fillUpdate(update);
            templateQuestionMapper.update(update, Wrappers.<SurveyTemplateVersionQuestion>lambdaUpdate()
                .eq(SurveyTemplateVersionQuestion::getVersionId, versionId)
                .in(SurveyTemplateVersionQuestion::getId, affected));
        }
    }

    /**
     * 模板逻辑规则配置态校验并构建实体（跳题 / 选项关联 / 题目关联）
     */
    private TemplateRuleBuildResult validateAndBuildTemplateRules(SurveyTemplateVersion version,
                                                                  List<LogicRuleSaveDto> ruleList) {
        // 加载关系行并经问卷域批量读取题目内容（题型/选项）用于规则校验
        Long versionId = version.getId();
        List<SurveyTemplateVersionQuestion> relations = templateQuestionMapper.selectList(
            Wrappers.<SurveyTemplateVersionQuestion>lambdaQuery()
                .eq(SurveyTemplateVersionQuestion::getVersionId, versionId)
                .ne(SurveyTemplateVersionQuestion::getEnable, QuestionEnableEnum.DELETED.getCode()));
        List<LogicRuleDefinitionSupport.RuleRelation> relationViews = relations.stream()
            .map(r -> new LogicRuleDefinitionSupport.RuleRelation(r.getId(), r.getQuestionId(), r.getQuestionNo()))
            .toList();
        Set<Long> questionIds = relations.stream()
            .map(SurveyTemplateVersionQuestion::getQuestionId).collect(Collectors.toSet());
        Map<Long, Question> questionMap = new HashMap<>();
        if (!questionIds.isEmpty()) {
            for (Map.Entry<Long, QuestionContentDto> entry : questionService.getQuestionContents(questionIds).entrySet()) {
                Question q = new Question();
                q.setId(entry.getKey());
                q.setQuestionType(entry.getValue().getQuestionType());
                q.setOptions(entry.getValue().getOptions());
                questionMap.put(entry.getKey(), q);
            }
        }
        LogicRuleDefinitionSupport.ValidationResult validation =
            LogicRuleDefinitionSupport.validate(relationViews, questionMap, ruleList);

        List<SurveyTemplateLogicRule> entities = new ArrayList<>(validation.rules().size());
        for (LogicRuleDefinitionSupport.ValidatedRule rule : validation.rules()) {
            SurveyTemplateLogicRule entity = new SurveyTemplateLogicRule();
            entity.setTemplateId(version.getTemplateId());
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
        return new TemplateRuleBuildResult(entities);
    }

    private record TemplateRuleBuildResult(List<SurveyTemplateLogicRule> entities) {
    }

    /**
     * 模板逻辑规则实体转 DTO
     */
    private LogicRuleDto toLogicRuleDto(SurveyTemplateLogicRule entity) {
        LogicRuleDto dto = new LogicRuleDto();
        dto.setId(entity.getId());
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
     * 获取可编辑的模板版本（草稿或启用中；新增模板默认启用，需允许直接配置题目）
     */
    private SurveyTemplateVersion requireEditableVersion(Long versionId) {
        if (versionId == null) {
            throw new ServiceException("模板版本ID不能为空");
        }
        SurveyTemplateVersion version = templateVersionMapper.selectById(versionId);
        if (version == null || Integer.valueOf(9).equals(version.getStatus())) {
            throw new ServiceException("模板版本不存在");
        }
        if (!Integer.valueOf(0).equals(version.getStatus()) && !Integer.valueOf(1).equals(version.getStatus())) {
            throw new ServiceException("仅草稿或启用中的模板版本可编辑");
        }
        return version;
    }

    /**
     * 根据保存入参构建模板版本题目关系行
     */
    private SurveyTemplateVersionQuestion buildRelation(SurveyTemplateVersion version, QuestionSaveDto dto,
                                                        Long questionId, Integer questionNo) {
        SurveyTemplateVersionQuestion relation = new SurveyTemplateVersionQuestion();
        relation.setTemplateId(version.getTemplateId());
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
     * 校验题目序号在模板版本内唯一
     */
    private void checkQuestionNoUnique(Long versionId, Integer questionNo, Long excludeId) {
        long count = templateQuestionMapper.selectCount(Wrappers.<SurveyTemplateVersionQuestion>lambdaQuery()
            .eq(SurveyTemplateVersionQuestion::getVersionId, versionId)
            .eq(SurveyTemplateVersionQuestion::getQuestionNo, questionNo)
            .ne(SurveyTemplateVersionQuestion::getEnable, QuestionEnableEnum.DELETED.getCode())
            .ne(excludeId != null, SurveyTemplateVersionQuestion::getId, excludeId));
        if (count > 0) {
            throw new ServiceException("题目序号在模板版本内重复: " + questionNo);
        }
    }

    /**
     * 校验题目码号在模板版本内唯一且长度合规
     */
    private void checkQuestionCodeUnique(Long versionId, String questionCode, Long excludeId) {
        if (StringUtils.isBlank(questionCode)) {
            return;
        }
        if (questionCode.length() > 32) {
            throw new ServiceException("题目码号长度不能超过32个字符");
        }
        long count = templateQuestionMapper.selectCount(Wrappers.<SurveyTemplateVersionQuestion>lambdaQuery()
            .eq(SurveyTemplateVersionQuestion::getVersionId, versionId)
            .eq(SurveyTemplateVersionQuestion::getQuestionCode, questionCode)
            .ne(SurveyTemplateVersionQuestion::getEnable, QuestionEnableEnum.DELETED.getCode())
            .ne(excludeId != null, SurveyTemplateVersionQuestion::getId, excludeId));
        if (count > 0) {
            throw new ServiceException("题目码号在模板版本内重复: " + questionCode);
        }
    }

    /**
     * 加载模板版本内 questionNo → 题型 映射（用于 rule_json 校验）
     */
    private Map<Integer, Integer> loadQuestionNoTypeMap(Long versionId, Long excludeRelationId) {
        List<SurveyTemplateVersionQuestion> relations = templateQuestionMapper.selectList(
            Wrappers.<SurveyTemplateVersionQuestion>lambdaQuery()
                .eq(SurveyTemplateVersionQuestion::getVersionId, versionId)
                .ne(SurveyTemplateVersionQuestion::getEnable, QuestionEnableEnum.DELETED.getCode())
                .ne(excludeRelationId != null, SurveyTemplateVersionQuestion::getId, excludeRelationId));
        Map<Integer, Integer> typeByNo = new HashMap<>();
        if (relations.isEmpty()) {
            return typeByNo;
        }
        Set<Long> qids = new HashSet<>();
        relations.forEach(r -> qids.add(r.getQuestionId()));
        Map<Long, Integer> typeById = new HashMap<>();
        for (Map.Entry<Long, QuestionContentDto> entry : questionService.getQuestionContents(qids).entrySet()) {
            typeById.put(entry.getKey(), entry.getValue().getQuestionType());
        }
        for (SurveyTemplateVersionQuestion rel : relations) {
            Integer type = typeById.get(rel.getQuestionId());
            if (type != null) {
                typeByNo.put(rel.getQuestionNo(), type);
            }
        }
        return typeByNo;
    }

    /**
     * 同步模板题目数量到模板表
     */
    private void syncTemplateQuestionCount(Long templateId, Long versionId) {
        // 统计目标版本（优先模板当前启用版本）启用题数，变化时才回写
        SurveyTemplate template = templateMapper.selectById(templateId);
        if (template == null) {
            return;
        }
        Long targetVersionId = template.getActiveVersionId() != null ? template.getActiveVersionId() : versionId;
        long count = templateQuestionMapper.selectCount(Wrappers.<SurveyTemplateVersionQuestion>lambdaQuery()
            .eq(SurveyTemplateVersionQuestion::getVersionId, targetVersionId)
            .eq(SurveyTemplateVersionQuestion::getEnable, QuestionEnableEnum.ENABLED.getCode()));
        if (!Objects.equals(template.getQuestionCount(), (int) count)) {
            SurveyTemplate update = new SurveyTemplate();
            update.setId(template.getId());
            update.setQuestionCount((int) count);
            SurveyAuditHelper.fillUpdate(update);
            templateMapper.updateById(update);
        }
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
