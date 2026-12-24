package org.dromara.survey.survey.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.survey.survey.domain.SurveyTemplate;
import org.dromara.survey.survey.domain.SurveyTemplateLogicRule;
import org.dromara.survey.survey.domain.SurveyTemplateVersion;
import org.dromara.survey.survey.domain.SurveyTemplateVersionQuestion;
import org.dromara.survey.support.utils.SurveyAuditHelper;
import org.dromara.survey.survey.mapper.SurveyTemplateLogicRuleMapper;
import org.dromara.survey.survey.mapper.SurveyTemplateMapper;
import org.dromara.survey.survey.mapper.SurveyTemplateVersionMapper;
import org.dromara.survey.survey.mapper.SurveyTemplateVersionQuestionMapper;
import org.dromara.survey.survey.service.ISurveyQuestionService;
import org.dromara.survey.survey.service.ISurveyService;
import org.dromara.survey.survey.service.ISurveyTemplateService;
import org.dromara.survey.survey.domain.dto.QuestionContentDto;
import org.dromara.survey.survey.domain.dto.SurveyTemplateDto;
import org.dromara.survey.survey.domain.dto.SurveyTemplateLogicRuleDto;
import org.dromara.survey.survey.domain.dto.SurveyTemplateSnapshotDto;
import org.dromara.survey.survey.domain.dto.SurveyTemplateVersionCreateDto;
import org.dromara.survey.survey.domain.dto.SurveyTemplateVersionDto;
import org.dromara.survey.survey.domain.dto.SurveyTemplateVersionQuestionDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 问卷模板服务实现
 */
@Service
@RequiredArgsConstructor
public class SurveyTemplateServiceImpl implements ISurveyTemplateService {

    private final SurveyTemplateMapper templateMapper;
    private final SurveyTemplateVersionMapper templateVersionMapper;
    private final SurveyTemplateVersionQuestionMapper templateQuestionMapper;
    private final SurveyTemplateLogicRuleMapper templateLogicRuleMapper;
    private final ISurveyQuestionService questionService;
    private final ISurveyService surveyService;

    /**
     * 分页查询模板列表（排除已删除，支持名称、分类、状态与公开状态筛选）
     */
    @Override
    public Page<SurveyTemplateDto> page(SurveyTemplateDto query, PageQuery pageQuery) {
        return templateMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(query));
    }

    /**
     * 构建模板列表查询条件（统一收口分页列表筛选与排序）
     */
    private LambdaQueryWrapper<SurveyTemplate> buildQueryWrapper(SurveyTemplateDto query) {
        LambdaQueryWrapper<SurveyTemplate> lqw = Wrappers.lambdaQuery();
        // 排除逻辑删除（status=9）
        lqw.ne(SurveyTemplate::getStatus, 9);
        if (query != null) {
            lqw.eq(query.getId() != null, SurveyTemplate::getId, query.getId());
            lqw.like(StringUtils.isNotBlank(query.getName()), SurveyTemplate::getName, query.getName());
            lqw.eq(StringUtils.isNotBlank(query.getCategory()), SurveyTemplate::getCategory, query.getCategory());
            lqw.like(StringUtils.isNotBlank(query.getTags()), SurveyTemplate::getTags, query.getTags());
            lqw.like(StringUtils.isNotBlank(query.getDescription()), SurveyTemplate::getDescription, query.getDescription());
            lqw.eq(query.getQuestionCount() != null, SurveyTemplate::getQuestionCount, query.getQuestionCount());
            lqw.eq(query.getDeptId() != null, SurveyTemplate::getDeptId, query.getDeptId());
            lqw.like(StringUtils.isNotBlank(query.getDeptName()), SurveyTemplate::getDeptName, query.getDeptName());
            lqw.eq(query.getIsPublic() != null, SurveyTemplate::getIsPublic, query.getIsPublic());
            lqw.eq(query.getStatus() != null, SurveyTemplate::getStatus, query.getStatus());
            lqw.eq(query.getActiveVersionId() != null, SurveyTemplate::getActiveVersionId, query.getActiveVersionId());
            lqw.eq(query.getActiveVersionNo() != null, SurveyTemplate::getActiveVersionNo, query.getActiveVersionNo());
            lqw.eq(query.getLatestVersionNo() != null, SurveyTemplate::getLatestVersionNo, query.getLatestVersionNo());
            lqw.eq(query.getSortOrder() != null, SurveyTemplate::getSortOrder, query.getSortOrder());
            lqw.eq(query.getCreator() != null, SurveyTemplate::getCreator, query.getCreator());
            lqw.eq(query.getUpdateTime() != null, SurveyTemplate::getUpdateTime, query.getUpdateTime());
            lqw.ge(query.getUpdateTimeStart() != null, SurveyTemplate::getUpdateTime, query.getUpdateTimeStart());
            lqw.le(query.getUpdateTimeEnd() != null, SurveyTemplate::getUpdateTime, query.getUpdateTimeEnd());
        }
        lqw.orderByAsc(SurveyTemplate::getSortOrder).orderByDesc(SurveyTemplate::getId);
        return lqw;
    }

    /**
     * 查询模板详情
     */
    @Override
    public SurveyTemplateDto get(Long id) {
        SurveyTemplate entity = requireTemplate(id);
        return MapstructUtils.convert(entity, SurveyTemplateDto.class);
    }

    /**
     * 新建模板并初始化 V1 启用版本（新增模板默认启用，可直接被问卷引用）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long save(SurveyTemplateDto dto) {
        if (dto == null || StringUtils.isBlank(dto.getName())) {
            throw new ServiceException("模板名称不能为空");
        }
        Date now = new Date();
        Long userId = LoginHelper.getUserId();
        // 创建模板主记录（默认启用，V1 版本号）
        SurveyTemplate templateDto = MapstructUtils.convert(dto, SurveyTemplate.class);
        templateDto.setId(null);
        templateDto.setStatus(1);
        templateDto.setQuestionCount(0);
        templateDto.setLatestVersionNo(1);
        if (templateDto.getIsPublic() == null) {
            templateDto.setIsPublic(0);
        }
        templateDto.setCreator(userId);
        templateDto.setUpdater(userId);
        templateDto.setCreateTime(now);
        templateDto.setUpdateTime(now);
        templateMapper.insert(templateDto);

        // 初始化 V1 启用版本并回写模板生效版本指针
        SurveyTemplateVersion version = new SurveyTemplateVersion();
        version.setTemplateId(templateDto.getId());
        version.setVersionNo(1);
        version.setTitle(templateDto.getName());
        version.setAnonymous(0);
        version.setOneResponse(1);
        version.setLimitScope(1);
        version.setAnswerMode(1);
        version.setBizKeyType(0);
        version.setStatus(1);
        version.setCreator(userId);
        version.setUpdater(userId);
        version.setCreateTime(now);
        version.setUpdateTime(now);
        templateVersionMapper.insert(version);

        templateDto.setActiveVersionId(version.getId());
        templateDto.setActiveVersionNo(version.getVersionNo());
        templateDto.setUpdateTime(now);
        templateMapper.updateById(templateDto);
        return templateDto.getId();
    }

    /**
     * 修改模板基础信息（仅更新基础字段，忽略状态类字段）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(SurveyTemplateDto dto) {
        SurveyTemplate existing = requireTemplate(dto == null ? null : dto.getId());
        if (dto.getName() != null && StringUtils.isBlank(dto.getName())) {
            throw new ServiceException("模板名称不能为空");
        }
        if (dto.getIsPublic() != null && dto.getIsPublic() != 0 && dto.getIsPublic() != 1) {
            throw new ServiceException("模板公开状态非法");
        }
        // 仅允许修改基础信息字段，避免入参覆盖 status/activeVersionId/questionCount 等状态字段
        SurveyTemplate entity = new SurveyTemplate();
        entity.setId(existing.getId());
        entity.setName(dto.getName());
        entity.setCategory(dto.getCategory());
        entity.setTags(dto.getTags());
        entity.setDescription(dto.getDescription());
        entity.setDeptId(dto.getDeptId());
        entity.setDeptName(dto.getDeptName());
        entity.setIsPublic(dto.getIsPublic());
        entity.setSortOrder(dto.getSortOrder());
        entity.setUpdater(LoginHelper.getUserId());
        entity.setUpdateTime(new Date());
        templateMapper.updateById(entity);
    }

    /**
     * 逻辑删除模板，已被问卷引用时拒绝
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void remove(List<Long> ids) {
        if (ids == null) {
            return;
        }
        for (Long id : ids) {
            SurveyTemplate template = requireTemplate(id);
            long referenced = surveyService.countBySourceTemplateId(id);
            // 已被问卷引用时禁止删除（只能停用）
            if (referenced > 0) {
                throw new ServiceException("模板已被问卷引用，只能停用，不能删除");
            }
            // 逻辑删除置 status=9
            template.setStatus(9);
            template.setUpdater(LoginHelper.getUserId());
            template.setUpdateTime(new Date());
            templateMapper.updateById(template);
        }
    }

    /**
     * 启用模板（要求已启用模板版本）
     */
    @Override
    public void enable(Long id) {
        SurveyTemplate template = requireTemplate(id);
        // 必须存在生效版本才能启用
        if (template.getActiveVersionId() == null) {
            throw new ServiceException("请先启用模板版本");
        }
        template.setStatus(1);
        template.setUpdater(LoginHelper.getUserId());
        template.setUpdateTime(new Date());
        templateMapper.updateById(template);
    }

    /**
     * 停用模板
     */
    @Override
    public void disable(Long id) {
        SurveyTemplate template = requireTemplate(id);
        template.setStatus(2);
        template.setUpdater(LoginHelper.getUserId());
        template.setUpdateTime(new Date());
        templateMapper.updateById(template);
    }

    /**
     * 查询模板版本列表（按版本号倒序）
     */
    @Override
    public List<SurveyTemplateVersionDto> listVersions(Long templateId) {
        // 排除已删除版本，按版本号倒序
        List<SurveyTemplateVersionDto> result = new ArrayList<>();
        for (SurveyTemplateVersion version : templateVersionMapper.selectList(
            Wrappers.<SurveyTemplateVersion>lambdaQuery()
                .eq(SurveyTemplateVersion::getTemplateId, templateId)
                .ne(SurveyTemplateVersion::getStatus, 9)
                .orderByDesc(SurveyTemplateVersion::getVersionNo))) {
            result.add(MapstructUtils.convert(version, SurveyTemplateVersionDto.class));
        }
        return result;
    }

    /**
     * 模板版本详情（版本设置/布局）
     */
    @Override
    public SurveyTemplateVersionDto getVersion(Long versionId) {
        // 排除已删除模板版本
        SurveyTemplateVersion version = versionId == null ? null : templateVersionMapper.selectById(versionId);
        if (version == null || Integer.valueOf(9).equals(version.getStatus())) {
            throw new ServiceException("模板版本不存在");
        }
        return MapstructUtils.convert(version, SurveyTemplateVersionDto.class);
    }

    /**
     * 按模板ID解析版本：versionId 为空取启用版本；无启用版本时取最新未删除版本
     */
    @Override
    public SurveyTemplateVersionDto resolveVersion(Long templateId, Long versionId) {
        SurveyTemplateDto template = get(templateId);
        // 未指定版本时取启用版本，无启用版本回退最新未删除版本
        Long targetVersionId = versionId != null ? versionId : template.getActiveVersionId();
        if (targetVersionId == null) {
            List<SurveyTemplateVersionDto> versions = listVersions(templateId);
            if (versions.isEmpty()) {
                throw new ServiceException("模板版本不存在");
            }
            targetVersionId = versions.get(0).getId();
        }
        SurveyTemplateVersionDto version = getVersion(targetVersionId);
        // 校验版本归属当前模板
        if (!templateId.equals(version.getTemplateId())) {
            throw new ServiceException("模板版本不存在");
        }
        return version;
    }

    /**
     * 查询模板版本题目列表并拼装题目库内容
     */
    @Override
    public List<SurveyTemplateVersionQuestionDto> listTemplateQuestions(Long versionId) {
        // 仅启用题目，按排序/题号升序
        List<SurveyTemplateVersionQuestion> entities = templateQuestionMapper.selectList(
            Wrappers.<SurveyTemplateVersionQuestion>lambdaQuery()
                .eq(SurveyTemplateVersionQuestion::getVersionId, versionId)
                .eq(SurveyTemplateVersionQuestion::getEnable, 0)
                .orderByAsc(SurveyTemplateVersionQuestion::getSortOrder)
                .orderByAsc(SurveyTemplateVersionQuestion::getQuestionNo));
        if (entities.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> questionIds = new HashSet<>();
        entities.forEach(e -> questionIds.add(e.getQuestionId()));
        // 批量加载题目库内容回填
        Map<Long, QuestionContentDto> questionMap = questionService.getQuestionContents(questionIds);

        List<SurveyTemplateVersionQuestionDto> result = new ArrayList<>(entities.size());
        for (SurveyTemplateVersionQuestion entity : entities) {
            SurveyTemplateVersionQuestionDto dto = MapstructUtils.convert(entity, SurveyTemplateVersionQuestionDto.class);
            QuestionContentDto question = questionMap.get(entity.getQuestionId());
            if (question != null) {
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
            }
            result.add(dto);
        }
        return result;
    }

    /**
     * 启用模板版本并切换模板生效版本指针
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void enableVersion(Long templateId, Long versionId) {
        SurveyTemplateVersion version = templateVersionMapper.selectById(versionId);
        // 校验版本存在、未删除且归属当前模板
        if (version == null || Integer.valueOf(9).equals(version.getStatus())
            || !templateId.equals(version.getTemplateId())) {
            throw new ServiceException("模板版本不存在");
        }
        SurveyTemplate template = requireTemplate(templateId);
        // 旧生效版本置停用(2)
        if (template.getActiveVersionId() != null && !template.getActiveVersionId().equals(versionId)) {
            SurveyTemplateVersion old = templateVersionMapper.selectById(template.getActiveVersionId());
            if (old != null) {
                old.setStatus(2);
                old.setUpdateTime(new Date());
                old.setUpdater(LoginHelper.getUserId());
                templateVersionMapper.updateById(old);
            }
        }
        // 新版本置启用，旧生效版本置停用
        version.setStatus(1);
        version.setUpdater(LoginHelper.getUserId());
        version.setUpdateTime(new Date());
        templateVersionMapper.updateById(version);
        // 重算启用题数并切换模板生效版本指针
        Long count = templateQuestionMapper.selectCount(Wrappers.<SurveyTemplateVersionQuestion>lambdaQuery()
            .eq(SurveyTemplateVersionQuestion::getVersionId, versionId)
            .eq(SurveyTemplateVersionQuestion::getEnable, 0));
        template.setActiveVersionId(version.getId());
        template.setActiveVersionNo(version.getVersionNo());
        template.setQuestionCount(count == null ? 0 : count.intValue());
        template.setStatus(1);
        template.setUpdater(LoginHelper.getUserId());
        template.setUpdateTime(new Date());
        templateMapper.updateById(template);
    }

    /**
     * 另存为新模板版本（复制指定来源版本的关系行、共享题目库内容；可切换启用指针）
     *
     * @param templateId 模板ID
     * @param dto        新版本参数
     * @return 新模板版本ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createVersion(Long templateId, SurveyTemplateVersionCreateDto dto) {
        SurveyTemplate template = requireTemplate(templateId);
        Long sourceVersionId = dto == null ? null : dto.getSourceVersionId();
        // 未指定来源版本时取当前生效版本，无启用版本回退最新未删除版本
        if (sourceVersionId == null) {
            sourceVersionId = template.getActiveVersionId();
        }
        SurveyTemplateVersion source;
        if (sourceVersionId != null) {
            source = templateVersionMapper.selectById(sourceVersionId);
            if (source == null || !templateId.equals(source.getTemplateId())
                || Integer.valueOf(9).equals(source.getStatus())) {
                throw new ServiceException("来源模板版本不存在");
            }
        } else {
            List<SurveyTemplateVersion> versions = templateVersionMapper.selectList(
                Wrappers.<SurveyTemplateVersion>lambdaQuery()
                    .eq(SurveyTemplateVersion::getTemplateId, templateId)
                    .ne(SurveyTemplateVersion::getStatus, 9)
                    .orderByDesc(SurveyTemplateVersion::getVersionNo));
            if (versions.isEmpty()) {
                throw new ServiceException("模板没有可复制的版本");
            }
            source = versions.get(0);
        }

        // 生成下一个版本号并复制来源版本设置（入参显式字段优先）
        int nextVersionNo = template.getLatestVersionNo() == null
            ? (source.getVersionNo() == null ? 1 : source.getVersionNo() + 1)
            : template.getLatestVersionNo() + 1;
        Date now = new Date();
        Long userId = LoginHelper.getUserId();
        SurveyTemplateVersion version = new SurveyTemplateVersion();
        version.setTemplateId(templateId);
        version.setVersionNo(nextVersionNo);
        version.setVersionName(dto != null && StringUtils.isNotBlank(dto.getVersionName())
            ? dto.getVersionName() : source.getVersionName());
        version.setTitle(dto != null && StringUtils.isNotBlank(dto.getTitle())
            ? dto.getTitle() : (StringUtils.isNotBlank(source.getTitle()) ? source.getTitle() : template.getName()));
        version.setAnonymous(dto != null && dto.getAnonymous() != null ? dto.getAnonymous() : source.getAnonymous());
        version.setOneResponse(dto != null && dto.getOneResponse() != null ? dto.getOneResponse() : source.getOneResponse());
        version.setLimitScope(dto != null && dto.getLimitScope() != null ? dto.getLimitScope() : source.getLimitScope());
        version.setAnswerMode(dto != null && dto.getAnswerMode() != null ? dto.getAnswerMode() : source.getAnswerMode());
        version.setBizKeyType(dto != null && dto.getBizKeyType() != null ? dto.getBizKeyType() : source.getBizKeyType());
        version.setLayoutJson(dto != null && dto.getLayoutJson() != null ? dto.getLayoutJson() : source.getLayoutJson());
        version.setStatus(0);
        SurveyAuditHelper.fillCreate(version);
        templateVersionMapper.insert(version);

        // 复制关系行、共享题目库内容（question_id 不变，题目译文随 question_id 自动共享）
        List<SurveyTemplateVersionQuestion> sourceQuestions = templateQuestionMapper.selectList(
            Wrappers.<SurveyTemplateVersionQuestion>lambdaQuery()
                .eq(SurveyTemplateVersionQuestion::getVersionId, source.getId())
                .ne(SurveyTemplateVersionQuestion::getEnable, 9)
                .orderByAsc(SurveyTemplateVersionQuestion::getSortOrder)
                .orderByAsc(SurveyTemplateVersionQuestion::getQuestionNo));
        Map<Long, Long> relationIdMap = new HashMap<>();
        for (SurveyTemplateVersionQuestion sq : sourceQuestions) {
            SurveyTemplateVersionQuestion copy = new SurveyTemplateVersionQuestion();
            copy.setTemplateId(templateId);
            copy.setVersionId(version.getId());
            copy.setVersionNo(nextVersionNo);
            copy.setQuestionId(sq.getQuestionId());
            copy.setQuestionNo(sq.getQuestionNo());
            copy.setQuestionCode(sq.getQuestionCode());
            copy.setRequired(sq.getRequired());
            copy.setRuleJson(sq.getRuleJson());
            copy.setLogicFlag(sq.getLogicFlag() == null ? 0 : sq.getLogicFlag());
            copy.setReminderText(sq.getReminderText());
            copy.setRelatedDepts(sq.getRelatedDepts());
            copy.setDeptId(sq.getDeptId());
            copy.setDeptName(sq.getDeptName());
            copy.setSortOrder(sq.getSortOrder());
            copy.setEnable(sq.getEnable());
            SurveyAuditHelper.fillCreate(copy);
            templateQuestionMapper.insert(copy);
            relationIdMap.put(sq.getId(), copy.getId());
        }
        // 复制模板逻辑规则并按新旧关系行ID重映射
        List<SurveyTemplateLogicRule> sourceRules = templateLogicRuleMapper.selectList(
            Wrappers.<SurveyTemplateLogicRule>lambdaQuery()
                .eq(SurveyTemplateLogicRule::getVersionId, source.getId()));
        for (SurveyTemplateLogicRule rule : sourceRules) {
            Long newSrc = relationIdMap.get(rule.getSrcQuestionId());
            if (newSrc == null) {
                throw new ServiceException("逻辑规则引用的题目不存在");
            }
            Long newTarget = null;
            if (rule.getTargetQuestionId() != null) {
                newTarget = relationIdMap.get(rule.getTargetQuestionId());
                if (newTarget == null) {
                    throw new ServiceException("逻辑规则引用的题目不存在");
                }
            }
            SurveyTemplateLogicRule copy = new SurveyTemplateLogicRule();
            copy.setTemplateId(templateId);
            copy.setVersionId(version.getId());
            copy.setVersionNo(nextVersionNo);
            copy.setRuleType(rule.getRuleType());
            copy.setRuleName(rule.getRuleName());
            copy.setSrcQuestionId(newSrc);
            copy.setSrcQuestionNo(rule.getSrcQuestionNo());
            copy.setSrcOptionKeys(rule.getSrcOptionKeys());
            copy.setTargetQuestionId(newTarget);
            copy.setTargetQuestionNo(rule.getTargetQuestionNo());
            copy.setJumpEndFlag(rule.getJumpEndFlag());
            SurveyAuditHelper.fillCreate(copy);
            templateLogicRuleMapper.insert(copy);
        }

        // 更新模板最新版本号
        template.setLatestVersionNo(nextVersionNo);
        SurveyAuditHelper.fillUpdate(template);
        templateMapper.updateById(template);
        // 按需切换生效版本
        if (dto != null && Boolean.TRUE.equals(dto.getSwitchActive())) {
            enableVersion(templateId, version.getId());
        }
        return version.getId();
    }

    /**
     * 解析并校验可引用的模板版本快照（启用模板 + 启用版本 + 可见性 + 题目可用性）
     */
    @Override
    public SurveyTemplateSnapshotDto resolveSnapshot(Long templateVersionId) {
        if (templateVersionId == null) {
            return null;
        }
        SurveyTemplateVersion version = templateVersionMapper.selectById(templateVersionId);
        // 模板版本须存在、未删除且处于启用状态
        if (version == null || Integer.valueOf(9).equals(version.getStatus())) {
            throw new ServiceException("模板版本不存在");
        }
        if (!Integer.valueOf(1).equals(version.getStatus())) {
            throw new ServiceException("仅可引用已启用的模板版本");
        }
        SurveyTemplate template = templateMapper.selectById(version.getTemplateId());
        // 模板须处于启用状态
        if (template == null || Integer.valueOf(9).equals(template.getStatus())
            || Integer.valueOf(2).equals(template.getStatus())) {
            throw new ServiceException("模板已停用或删除");
        }
        // 可见性校验：公开模板、创建人或同科室可用
        Long userId = LoginHelper.getUserId();
        Long userDeptId = LoginHelper.getDeptId();
        boolean permitted = Integer.valueOf(1).equals(template.getIsPublic())
            || (userId != null && userId.equals(template.getCreator()))
            || (userDeptId != null && userDeptId.equals(template.getDeptId()));
        if (!permitted) {
            throw new ServiceException("无权使用该模板");
        }
        // 读取启用题目并逐个校验题目库题目可复用（存在/启用/可见）
        List<SurveyTemplateVersionQuestion> templateQuestions = templateQuestionMapper.selectList(
            Wrappers.<SurveyTemplateVersionQuestion>lambdaQuery()
                .eq(SurveyTemplateVersionQuestion::getVersionId, version.getId())
                .eq(SurveyTemplateVersionQuestion::getEnable, 0)
                .orderByAsc(SurveyTemplateVersionQuestion::getSortOrder)
                .orderByAsc(SurveyTemplateVersionQuestion::getQuestionNo));
        List<SurveyTemplateVersionQuestionDto> questionDtos = new ArrayList<>(templateQuestions.size());
        for (SurveyTemplateVersionQuestion tq : templateQuestions) {
            questionService.validateTemplateQuestionReusable(tq.getQuestionId(), tq.getQuestionNo());
            questionDtos.add(MapstructUtils.convert(tq, SurveyTemplateVersionQuestionDto.class));
        }
        // 读取模板逻辑规则
        List<SurveyTemplateLogicRule> ruleEntities = templateLogicRuleMapper.selectList(
            Wrappers.<SurveyTemplateLogicRule>lambdaQuery()
                .eq(SurveyTemplateLogicRule::getVersionId, version.getId())
                .orderByAsc(SurveyTemplateLogicRule::getRuleType)
                .orderByAsc(SurveyTemplateLogicRule::getSrcQuestionNo)
                .orderByAsc(SurveyTemplateLogicRule::getId));
        List<SurveyTemplateLogicRuleDto> logicRules = new ArrayList<>(ruleEntities.size());
        for (SurveyTemplateLogicRule rule : ruleEntities) {
            SurveyTemplateLogicRuleDto dto = new SurveyTemplateLogicRuleDto();
            dto.setId(rule.getId());
            dto.setTemplateId(rule.getTemplateId());
            dto.setVersionId(rule.getVersionId());
            dto.setVersionNo(rule.getVersionNo());
            dto.setRuleType(rule.getRuleType());
            dto.setRuleName(rule.getRuleName());
            dto.setSrcQuestionId(rule.getSrcQuestionId());
            dto.setSrcQuestionNo(rule.getSrcQuestionNo());
            dto.setSrcOptionKeys(rule.getSrcOptionKeys());
            dto.setTargetQuestionId(rule.getTargetQuestionId());
            dto.setTargetQuestionNo(rule.getTargetQuestionNo());
            dto.setJumpEndFlag(rule.getJumpEndFlag());
            logicRules.add(dto);
        }
        // 组装模板快照（布局/题目/逻辑规则）
        SurveyTemplateSnapshotDto snapshot = new SurveyTemplateSnapshotDto();
        snapshot.setTemplateId(template.getId());
        snapshot.setTemplateVersionId(version.getId());
        snapshot.setTemplateVersionNo(version.getVersionNo());
        snapshot.setLayoutJson(version.getLayoutJson());
        snapshot.setQuestions(questionDtos);
        snapshot.setLogicRules(logicRules);
        return snapshot;
    }

    /**
     * 获取模板实体，不存在或已删除时抛出异常
     */
    private SurveyTemplate requireTemplate(Long id) {
        SurveyTemplate template = id == null ? null : templateMapper.selectById(id);
        if (template == null || Integer.valueOf(9).equals(template.getStatus())) {
            throw new ServiceException("模板不存在");
        }
        return template;
    }
}
