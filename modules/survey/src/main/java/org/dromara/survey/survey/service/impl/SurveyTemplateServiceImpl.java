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
import org.dromara.survey.survey.domain.SurveyVersion;
import org.dromara.survey.survey.domain.SurveyVersionQuestion;
import org.dromara.survey.survey.domain.enums.QuestionEnableEnum;
import org.dromara.survey.support.utils.SurveyAuditHelper;
import org.dromara.survey.survey.domain.SurveyInfo;
import org.dromara.survey.survey.mapper.QuestionMapper;
import org.dromara.survey.survey.mapper.SurveyInfoMapper;
import org.dromara.survey.survey.mapper.SurveyTemplateMapper;
import org.dromara.survey.survey.mapper.SurveyTemplateVersionMapper;
import org.dromara.survey.survey.mapper.SurveyTemplateVersionQuestionMapper;
import org.dromara.survey.survey.mapper.SurveyVersionMapper;
import org.dromara.survey.survey.mapper.SurveyVersionQuestionMapper;
import org.dromara.survey.survey.support.QuestionCowSupport;
import org.dromara.survey.survey.support.TranslationCompletenessChecker;
import org.dromara.survey.survey.service.ISurveyService;
import org.dromara.survey.survey.service.ISurveyTemplateService;
import org.dromara.survey.survey.service.dto.FromTemplateDto;
import org.dromara.survey.survey.service.dto.SurveyCreateResultDto;
import org.dromara.survey.survey.service.dto.SurveySaveDto;
import org.dromara.survey.survey.service.dto.SurveyTemplateDto;
import org.dromara.survey.survey.service.dto.SurveyTemplateVersionCreateDto;
import org.dromara.survey.survey.service.dto.SurveyTemplateVersionDto;
import org.dromara.survey.survey.service.dto.SurveyTemplateVersionQuestionDto;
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
    private final SurveyVersionQuestionMapper versionQuestionMapper;
    private final SurveyInfoMapper surveyInfoMapper;
    private final SurveyVersionMapper surveyVersionMapper;
    private final QuestionMapper questionMapper;
    private final ISurveyService surveyService;
    private final QuestionCowSupport cowSupport;
    private final TranslationCompletenessChecker completenessChecker;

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

    @Override
    public SurveyTemplateDto get(Long id) {
        SurveyTemplate entity = requireTemplate(id);
        return MapstructUtils.convert(entity, SurveyTemplateDto.class);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long save(SurveyTemplateDto dto) {
        if (dto == null || StringUtils.isBlank(dto.getName())) {
            throw new ServiceException("模板名称不能为空");
        }
        Date now = new Date();
        Long userId = LoginHelper.getUserId();
        SurveyTemplate template = MapstructUtils.convert(dto, SurveyTemplate.class);
        template.setId(null);
        template.setStatus(0);
        template.setQuestionCount(0);
        template.setLatestVersionNo(1);
        if (template.getIsPublic() == null) {
            template.setIsPublic(0);
        }
        template.setCreator(userId);
        template.setUpdater(userId);
        template.setCreateTime(now);
        template.setUpdateTime(now);
        templateMapper.insert(template);

        SurveyTemplateVersion version = new SurveyTemplateVersion();
        version.setTemplateId(template.getId());
        version.setVersionNo(1);
        version.setTitle(template.getName());
        version.setAnonymous(0);
        version.setOneResponse(1);
        version.setLimitScope(1);
        version.setAnswerMode(1);
        version.setBizKeyType(0);
        version.setStatus(0);
        version.setCreator(userId);
        version.setUpdater(userId);
        version.setCreateTime(now);
        version.setUpdateTime(now);
        templateVersionMapper.insert(version);
        return template.getId();
    }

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

    @Override
    public void disable(Long id) {
        SurveyTemplate template = requireTemplate(id);
        template.setStatus(2);
        template.setUpdater(LoginHelper.getUserId());
        template.setUpdateTime(new Date());
        templateMapper.updateById(template);
    }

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

    @Override
    public SurveyTemplateVersionDto getVersion(Long versionId) {
        SurveyTemplateVersion version = versionId == null ? null : templateVersionMapper.selectById(versionId);
        if (version == null || Integer.valueOf(9).equals(version.getStatus())) {
            throw new ServiceException("模板版本不存在");
        }
        return MapstructUtils.convert(version, SurveyTemplateVersionDto.class);
    }

    @Override
    public List<SurveyTemplateVersionQuestionDto> listTemplateQuestions(Long versionId) {
        List<SurveyTemplateVersionQuestionDto> result = new ArrayList<>();
        for (SurveyTemplateVersionQuestion entity : templateQuestionMapper.selectList(
            Wrappers.<SurveyTemplateVersionQuestion>lambdaQuery()
                .eq(SurveyTemplateVersionQuestion::getVersionId, versionId)
                .eq(SurveyTemplateVersionQuestion::getEnable, 0)
                .orderByAsc(SurveyTemplateVersionQuestion::getSortOrder)
                .orderByAsc(SurveyTemplateVersionQuestion::getQuestionNo))) {
            result.add(MapstructUtils.convert(entity, SurveyTemplateVersionQuestionDto.class));
        }
        return result;
    }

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
        SurveyCreateResultDto result = surveyService.create(saveDto);

        // 记录来源模板（只读冗余，不参与业务逻辑）
        SurveyInfo surveyPatch = new SurveyInfo();
        surveyPatch.setId(result.getSurveyId());
        surveyPatch.setSourceTemplateId(template.getId());
        surveyPatch.setSourceTemplateVersionNo(version.getVersionNo());
        SurveyAuditHelper.fillUpdate(surveyPatch);
        surveyInfoMapper.updateById(surveyPatch);

        List<SurveyTemplateVersionQuestion> templateQuestions = templateQuestionMapper.selectList(
            Wrappers.<SurveyTemplateVersionQuestion>lambdaQuery()
                .eq(SurveyTemplateVersionQuestion::getVersionId, version.getId())
                .eq(SurveyTemplateVersionQuestion::getEnable, 0)
                .orderByAsc(SurveyTemplateVersionQuestion::getSortOrder));
        // 校验模板引用的题目库行仍存在且启用/可见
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
        Date now = new Date();
        int no = 1;
        int enabledCount = 0;
        for (SurveyTemplateVersionQuestion tq : templateQuestions) {
            SurveyVersionQuestion relation = new SurveyVersionQuestion();
            relation.setSurveyId(result.getSurveyId());
            relation.setVersionId(result.getVersionId());
            relation.setVersionNo(result.getVersionNo());
            relation.setQuestionId(tq.getQuestionId());
            relation.setQuestionNo(tq.getQuestionNo() != null ? tq.getQuestionNo() : no);
            relation.setQuestionCode(tq.getQuestionCode());
            relation.setRequired(tq.getRequired());
            relation.setRuleJson(tq.getRuleJson());
            relation.setLogicFlag(tq.getLogicFlag());
            relation.setReminderText(tq.getReminderText());
            relation.setRelatedDepts(tq.getRelatedDepts());
            relation.setDeptId(tq.getDeptId());
            relation.setDeptName(tq.getDeptName());
            relation.setSortOrder(tq.getSortOrder());
            relation.setEnable(0);
            relation.setCreator(userId);
            relation.setUpdater(userId);
            relation.setCreateTime(now);
            relation.setUpdateTime(now);
            versionQuestionMapper.insert(relation);
            enabledCount++;
            no++;
        }
        // 新版本补齐 layoutJson 与题目数（模板 V1 默认设置由 SurveyService.create 写入）
        SurveyVersion versionPatch = new SurveyVersion();
        versionPatch.setId(result.getVersionId());
        versionPatch.setLayoutJson(version.getLayoutJson());
        versionPatch.setQuestionCount(enabledCount);
        SurveyAuditHelper.fillUpdate(versionPatch);
        surveyVersionMapper.updateById(versionPatch);
        // §5.2.1 / §5.12 译文完整性门禁：校验新版本语言（defaultLang）下全部题目译文
        completenessChecker.validate(result.getVersionId(), Set.of(saveDto.getDefaultLang() == null ? 0 : saveDto.getDefaultLang()));
        return result;
    }

    private SurveyTemplate requireTemplate(Long id) {
        SurveyTemplate template = id == null ? null : templateMapper.selectById(id);
        if (template == null || Integer.valueOf(9).equals(template.getStatus())) {
            throw new ServiceException("模板不存在");
        }
        return template;
    }
}
