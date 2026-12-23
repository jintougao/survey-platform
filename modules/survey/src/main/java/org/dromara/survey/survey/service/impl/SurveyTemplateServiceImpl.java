package org.dromara.survey.survey.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.survey.survey.domain.SurveyTemplate;
import org.dromara.survey.survey.domain.SurveyTemplateVersion;
import org.dromara.survey.survey.domain.SurveyTemplateVersionQuestion;
import org.dromara.survey.survey.domain.Question;
import org.dromara.survey.support.utils.SurveyAuditHelper;
import org.dromara.survey.survey.domain.SurveyInfo;
import org.dromara.survey.survey.mapper.QuestionMapper;
import org.dromara.survey.survey.mapper.SurveyInfoMapper;
import org.dromara.survey.survey.mapper.SurveyTemplateMapper;
import org.dromara.survey.survey.mapper.SurveyTemplateVersionMapper;
import org.dromara.survey.survey.mapper.SurveyTemplateVersionQuestionMapper;
import org.dromara.survey.survey.service.ISurveyService;
import org.dromara.survey.survey.service.ISurveyTemplateService;
import org.dromara.survey.survey.domain.dto.FromTemplateDto;
import org.dromara.survey.survey.domain.dto.SurveyCreateResultDto;
import org.dromara.survey.survey.domain.dto.SurveySaveDto;
import org.dromara.survey.survey.domain.dto.SurveyTemplateDto;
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
    private final SurveyInfoMapper surveyInfoMapper;
    private final QuestionMapper questionMapper;
    private final ISurveyService surveyService;

    /**
     * 分页查询模板列表（排除已删除，支持名称、分类、状态与公开状态筛选）
     */
    @Override
    public Page<SurveyTemplateDto> page(SurveyTemplateDto query, PageQuery pageQuery) {
        QueryWrapper<SurveyTemplate> wrapper = new QueryWrapper<>();
        if (query != null) {
            wrapper.like(StringUtils.isNotBlank(query.getName()), "name", query.getName());
            wrapper.eq(StringUtils.isNotBlank(query.getCategory()), "category", query.getCategory());
            wrapper.eq(query.getStatus() != null, "status", query.getStatus());
            wrapper.eq(query.getIsPublic() != null, "is_public", query.getIsPublic());
        }
        wrapper.ne("status", 9);
        wrapper.orderByAsc("sort_order").orderByDesc("id");
        Page<SurveyTemplate> page = templateMapper.selectPage(pageQuery.build(), wrapper);
        Page<SurveyTemplateDto> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        List<SurveyTemplateDto> records = new ArrayList<>();
        for (SurveyTemplate entity : page.getRecords()) {
            records.add(MapstructUtils.convert(entity, SurveyTemplateDto.class));
        }
        result.setRecords(records);
        return result;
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
            long referenced = surveyInfoMapper.selectCount(Wrappers.<SurveyInfo>lambdaQuery()
                .eq(SurveyInfo::getSourceTemplateId, id));
            if (referenced > 0) {
                throw new ServiceException("模板已被问卷引用，只能停用，不能删除");
            }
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
        SurveyTemplateVersion version = versionId == null ? null : templateVersionMapper.selectById(versionId);
        if (version == null || Integer.valueOf(9).equals(version.getStatus())) {
            throw new ServiceException("模板版本不存在");
        }
        return MapstructUtils.convert(version, SurveyTemplateVersionDto.class);
    }

    /**
     * 查询模板版本题目列表并拼装题目库内容
     */
    @Override
    public List<SurveyTemplateVersionQuestionDto> listTemplateQuestions(Long versionId) {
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
        Map<Long, Question> questionMap = new HashMap<>();
        questionMapper.selectBatchIds(questionIds).forEach(q -> questionMap.put(q.getId(), q));

        List<SurveyTemplateVersionQuestionDto> result = new ArrayList<>(entities.size());
        for (SurveyTemplateVersionQuestion entity : entities) {
            SurveyTemplateVersionQuestionDto dto = MapstructUtils.convert(entity, SurveyTemplateVersionQuestionDto.class);
            Question question = questionMap.get(entity.getQuestionId());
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
    public void enableVersion(Long versionId) {
        SurveyTemplateVersion version = templateVersionMapper.selectById(versionId);
        if (version == null || Integer.valueOf(9).equals(version.getStatus())) {
            throw new ServiceException("模板版本不存在");
        }
        SurveyTemplate template = requireTemplate(version.getTemplateId());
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
        version.setStatus(1);
        version.setUpdater(LoginHelper.getUserId());
        version.setUpdateTime(new Date());
        templateVersionMapper.updateById(version);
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
            copy.setLogicFlag(0);
            copy.setReminderText(sq.getReminderText());
            copy.setRelatedDepts(sq.getRelatedDepts());
            copy.setDeptId(sq.getDeptId());
            copy.setDeptName(sq.getDeptName());
            copy.setSortOrder(sq.getSortOrder());
            copy.setEnable(sq.getEnable());
            SurveyAuditHelper.fillCreate(copy);
            templateQuestionMapper.insert(copy);
        }

        template.setLatestVersionNo(nextVersionNo);
        SurveyAuditHelper.fillUpdate(template);
        templateMapper.updateById(template);
        if (dto != null && Boolean.TRUE.equals(dto.getSwitchActive())) {
            enableVersion(version.getId());
        }
        return version.getId();
    }

    /**
     * 引用模板创建问卷（复制模板题目关系行到问卷版本）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public SurveyCreateResultDto fromTemplate(FromTemplateDto dto) {
        if (dto == null || dto.getTemplateVersionId() == null) {
            throw new ServiceException("模板版本不能为空");
        }
        SurveyTemplateVersion version = templateVersionMapper.selectById(dto.getTemplateVersionId());
        if (version == null || Integer.valueOf(9).equals(version.getStatus())) {
            throw new ServiceException("模板版本不存在");
        }
        if (!Integer.valueOf(1).equals(version.getStatus())) {
            throw new ServiceException("仅可引用已启用的模板版本");
        }
        SurveyTemplate template = templateMapper.selectById(version.getTemplateId());
        if (template == null || Integer.valueOf(9).equals(template.getStatus()) || Integer.valueOf(2).equals(template.getStatus())) {
            throw new ServiceException("模板已停用或删除");
        }
        // §5.2.1 模板权限：公开模板 / 同机构 / 创建人可见
        Long userId = LoginHelper.getUserId();
        Long userDeptId = LoginHelper.getDeptId();
        boolean permitted = Integer.valueOf(1).equals(template.getIsPublic())
            || (userId != null && userId.equals(template.getCreator()))
            || (userDeptId != null && userDeptId.equals(template.getDeptId()));
        if (!permitted) {
            throw new ServiceException("无权使用该模板");
        }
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
        // 模板校验、快照题目复制、来源记录、layoutJson 与译文完整性校验统一由 SurveyService.create 完成
        return surveyService.create(saveDto);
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
