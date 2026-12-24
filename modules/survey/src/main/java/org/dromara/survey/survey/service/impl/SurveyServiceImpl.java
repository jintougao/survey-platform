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
import org.dromara.survey.survey.domain.SurveyInfo;
import org.dromara.survey.survey.domain.enums.SurveyStatusEnum;
import org.dromara.survey.survey.domain.dto.SurveyDeleteResultDto;
import org.dromara.survey.survey.domain.dto.SurveyDetailDto;
import org.dromara.survey.survey.domain.dto.SurveyDto;
import org.dromara.survey.survey.domain.dto.SurveyQueryDto;
import org.dromara.survey.survey.domain.dto.SurveySaveDto;
import org.dromara.survey.survey.domain.dto.SurveyVersionDto;
import org.dromara.survey.survey.mapper.SurveyInfoMapper;
import org.dromara.survey.survey.service.ISurveyQuestionService;
import org.dromara.survey.survey.service.ISurveyService;
import org.dromara.survey.survey.service.ISurveyTextService;
import org.dromara.survey.survey.service.ISurveyVersionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 问卷管理 Service 实现（问卷域：仅维护 survey_info 表）
 */
@RequiredArgsConstructor
@Service
public class SurveyServiceImpl implements ISurveyService {

    private final SurveyInfoMapper baseMapper;
    private final ISurveyVersionService surveyVersionService;
    private final ISurveyQuestionService surveyQuestionService;
    private final ISurveyTextService surveyTextService;

    /**
     * 分页查询问卷列表
     */
    @Override
    public Page<SurveyDto> page(SurveyQueryDto query, PageQuery pageQuery) {
        Page<SurveyDto> page = baseMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(query, false));
        // 列表展示以最新已审批通过版本为准
        applyLatestApprovedVersion(page.getRecords());
        return page;
    }

    /**
     * 查询全部未删除问卷（按ID倒序；开放平台等场景使用）
     */
    @Override
    public List<SurveyDto> listAll() {
        return baseMapper.selectVoList(Wrappers.<SurveyInfo>lambdaQuery()
            .ne(SurveyInfo::getStatus, SurveyStatusEnum.DELETED.getCode())
            .orderByDesc(SurveyInfo::getId));
    }

    /**
     * 查询问卷详情（含当前生效版本摘要）
     */
    @Override
    public SurveyDetailDto detail(Long id) {
        return detail(id, null);
    }

    /**
     * 查询问卷详情（问卷基本信息 + 最新已审批通过版本摘要/题目/逻辑规则）
     */
    @Override
    public SurveyDetailDto detail(Long id, Long versionId) {
        SurveyDto dto = baseMapper.selectVoById(id);
        // 问卷不存在或已删除时阻断
        if (dto == null || SurveyStatusEnum.DELETED.getCode().equals(dto.getStatus())) {
            throw new ServiceException("问卷不存在");
        }
        SurveyDetailDto detail = MapstructUtils.convert(dto, SurveyDetailDto.class);
        // 查询最新已审批通过版本，用于详情展示题目/逻辑规则
        SurveyVersionDto target = surveyVersionService.findLatestApproved(id);
        if (target != null) {
            // 列表与详情统一以最新已审批通过版本为准，避免草稿/驳回版本覆盖展示内容
            if (StringUtils.isNotBlank(target.getTitle())) {
                detail.setTitle(target.getTitle());
            }
            detail.setCoverImage(target.getCoverImage());
            detail.setActiveVersionId(target.getId());
            detail.setActiveVersionNo(target.getVersionNo());
            detail.setActiveVersion(target);
            detail.setVersion(target);
            detail.setQuestions(surveyQuestionService.listVersionQuestions(target.getId(), true));
            detail.setLogicRules(surveyQuestionService.listLogicRules(target.getId()));
        }
        return detail;
    }

    /**
     * 新建问卷基础信息（不创建版本；来源模板信息可选）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public SurveyDto createBasic(SurveySaveDto dto, Long sourceTemplateId, Integer sourceTemplateVersionNo) {
        if (dto == null) {
            throw new ServiceException("问卷信息不能为空");
        }
        // 校验基础字段后写入默认状态/版本号与审批开关
        validateSurveySave(dto);
        SurveyInfo survey = new SurveyInfo();
        applySurveyFields(survey, dto);
        survey.setStatus(SurveyStatusEnum.DRAFT.getCode());
        survey.setLatestVersionNo(1);
        survey.setApprovalRequired(dto.getApprovalRequired() == null ? 1 : dto.getApprovalRequired());
        survey.setSortOrder(dto.getSortOrder() == null ? 0 : dto.getSortOrder());
        survey.setBelongScope(dto.getBelongScope() == null ? 1 : dto.getBelongScope());
        survey.setSourceTemplateId(sourceTemplateId);
        survey.setSourceTemplateVersionNo(sourceTemplateVersionNo);
        SurveyAuditHelper.fillCreate(survey);
        baseMapper.insert(survey);
        return MapstructUtils.convert(survey, SurveyDto.class);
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
        // 校验存在且未删除，仅更新基础字段与可编辑开关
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
     * 软删问卷（进入回收站）；存在应答数据、生效版本或审批中实例时返回失败结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public SurveyDeleteResultDto delete(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return deleteFail(0L, "问卷ID不能为空");
        }
        // 过滤不存在或已删除的目标，无目标直接返回成功
        List<SurveyInfo> targets = new ArrayList<>();
        for (Long id : ids) {
            SurveyInfo survey = baseMapper.selectById(id);
            if (survey == null || SurveyStatusEnum.DELETED.getCode().equals(survey.getStatus())) {
                continue;
            }
            targets.add(survey);
        }
        if (targets.isEmpty()) {
            return deleteSuccess();
        }
        // 先校验全部目标再执行软删，失败时不产生部分删除
        // 存在应答数据时阻断删除，返回已回收数量
        long totalAnswers = 0L;
        for (SurveyInfo survey : targets) {
            totalAnswers += baseMapper.countAnswers(survey.getId());
        }
        if (totalAnswers > 0) {
            return deleteFail(totalAnswers, "这份问卷已回收" + totalAnswers
                + "份数据，不能删除。如需停止使用，请改为结束问卷或停止收集。");
        }
        // 存在生效版本或审批中实例时阻断删除
        for (SurveyInfo survey : targets) {
            if (survey.getActiveVersionId() != null) {
                return deleteFail(0L, "问卷存在生效版本，请先下线，历史答卷需保留");
            }
            if (baseMapper.countPendingApprovals(survey.getId()) > 0) {
                return deleteFail(0L, "问卷存在审批中实例，无法删除");
            }
        }
        // 全部校验通过后逐条软删（记录删除时间/操作人）
        for (SurveyInfo survey : targets) {
            survey.setStatus(SurveyStatusEnum.DELETED.getCode());
            survey.setDelTime(new java.util.Date());
            survey.setDelBy(LoginHelper.getUserId());
            SurveyAuditHelper.fillUpdate(survey);
            baseMapper.updateById(survey);
        }
        return deleteSuccess();
    }

    /**
     * 构造问卷删除成功结果
     */
    private SurveyDeleteResultDto deleteSuccess() {
        SurveyDeleteResultDto result = new SurveyDeleteResultDto();
        result.setSuccess(true);
        result.setAnswerCount(0L);
        return result;
    }

    /**
     * 构造问卷删除失败结果
     */
    private SurveyDeleteResultDto deleteFail(long answerCount, String message) {
        SurveyDeleteResultDto result = new SurveyDeleteResultDto();
        result.setSuccess(false);
        result.setAnswerCount(answerCount);
        result.setMessage(message);
        return result;
    }

    /**
     * 查询问卷基本信息（不过滤已删除，由调用方按 status 判定）；不存在时抛出异常
     */
    @Override
    public SurveyDto getBasic(Long surveyId) {
        SurveyDto dto = findBasic(surveyId);
        if (dto == null) {
            throw new ServiceException("问卷不存在");
        }
        return dto;
    }

    /**
     * 查询问卷基本信息（不过滤已删除）；不存在时返回 null
     */
    @Override
    public SurveyDto findBasic(Long surveyId) {
        if (surveyId == null) {
            return null;
        }
        return baseMapper.selectVoById(surveyId);
    }

    /**
     * 刷新问卷已创建的最大版本号
     */
    @Override
    public void updateLatestVersionNo(Long surveyId, int latestVersionNo) {
        SurveyInfo survey = baseMapper.selectById(surveyId);
        if (survey == null) {
            return;
        }
        survey.setLatestVersionNo(latestVersionNo);
        SurveyAuditHelper.fillUpdate(survey);
        baseMapper.updateById(survey);
    }

    /**
     * 同步问卷标题（版本标题为最新标题时回写问卷主表）
     */
    @Override
    public void updateTitle(Long surveyId, String title) {
        SurveyInfo survey = baseMapper.selectById(surveyId);
        if (survey == null) {
            return;
        }
        survey.setTitle(title);
        SurveyAuditHelper.fillUpdate(survey);
        baseMapper.updateById(survey);
    }

    /**
     * 无生效版本时问卷状态置为待审批
     */
    @Override
    public void markPendingApprovalIfNoActiveVersion(Long surveyId) {
        SurveyInfo survey = baseMapper.selectById(surveyId);
        // 已有生效版本时不改变问卷状态
        if (survey == null || survey.getActiveVersionId() != null) {
            return;
        }
        survey.setStatus(SurveyStatusEnum.PENDING_APPROVAL.getCode());
        SurveyAuditHelper.fillUpdate(survey);
        baseMapper.updateById(survey);
    }

    /**
     * 无生效版本时问卷状态恢复草稿
     */
    @Override
    public void markDraftIfNoActiveVersion(Long surveyId) {
        SurveyInfo survey = baseMapper.selectById(surveyId);
        // 已有生效版本时不改变问卷状态
        if (survey == null || survey.getActiveVersionId() != null) {
            return;
        }
        survey.setStatus(SurveyStatusEnum.DRAFT.getCode());
        SurveyAuditHelper.fillUpdate(survey);
        baseMapper.updateById(survey);
    }

    /**
     * 版本生效：问卷置为已发布并记录生效版本指针
     */
    @Override
    public void publishVersion(Long surveyId, Long versionId, Integer versionNo, String title) {
        SurveyInfo survey = baseMapper.selectById(surveyId);
        if (survey == null) {
            return;
        }
        // 记录生效版本指针、置为已发布并回写标题
        survey.setActiveVersionId(versionId);
        survey.setActiveVersionNo(versionNo);
        survey.setStatus(SurveyStatusEnum.PUBLISHED.getCode());
        if (StringUtils.isNotBlank(title)) {
            survey.setTitle(title);
        }
        SurveyAuditHelper.fillUpdate(survey);
        baseMapper.updateById(survey);
    }

    /**
     * 统计引用指定模板的问卷数
     */
    @Override
    public long countBySourceTemplateId(Long templateId) {
        return baseMapper.selectCount(Wrappers.<SurveyInfo>lambdaQuery()
            .eq(SurveyInfo::getSourceTemplateId, templateId));
    }

    /**
     * 将分页列表项替换为最新已审批通过版本的标题/封面/生效版本标识
     */
    private void applyLatestApprovedVersion(List<SurveyDto> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        // 批量查出各问卷最新已审批版本后回填列表项
        List<Long> surveyIds = new ArrayList<>();
        for (SurveyDto dto : records) {
            if (dto.getId() != null) {
                surveyIds.add(dto.getId());
            }
        }
        Map<Long, SurveyVersionDto> approvedVersions = new HashMap<>();
        for (SurveyVersionDto version : surveyVersionService.listLatestApprovedBySurveyIds(surveyIds)) {
            approvedVersions.putIfAbsent(version.getSurveyId(), version);
        }
        for (SurveyDto dto : records) {
            SurveyVersionDto version = approvedVersions.get(dto.getId());
            if (version == null) {
                continue;
            }
            if (StringUtils.isNotBlank(version.getTitle())) {
                dto.setTitle(version.getTitle());
            }
            dto.setCoverImage(version.getCoverImage());
            dto.setActiveVersionId(version.getId());
            dto.setActiveVersionNo(version.getVersionNo());
        }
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
        Page<SurveyDto> page = baseMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(query, true));
        // 回收站查询仅含已软删数据
        applyLatestApprovedVersion(page.getRecords());
        return page;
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
        // 校验目标均处于回收站，恢复为草稿并清空删除标记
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
            // 逐条校验处于回收站且名称匹配确认
            if (survey == null || !SurveyStatusEnum.DELETED.getCode().equals(survey.getStatus())) {
                throw new ServiceException("回收站中不存在该问卷: " + id);
            }
            if (StringUtils.isBlank(confirmTitle) || !confirmTitle.equals(survey.getTitle())) {
                throw new ServiceException("请输入正确的问卷名称确认删除");
            }
            // 删除主表后级联清理版本/题目/文案
            baseMapper.deleteById(id);
            surveyVersionService.deleteBySurvey(id);
            surveyQuestionService.deleteBySurvey(id);
            surveyTextService.deleteBySurvey(id);
        }
    }

    /**
     * 构建问卷查询条件（问卷列表 / 回收站共用）
     *
     * @param query   查询条件 DTO
     * @param recycle true 回收站（仅已软删数据，按删除时间倒序）；false 问卷列表（排除已删除）
     */
    private LambdaQueryWrapper<SurveyInfo> buildQueryWrapper(SurveyQueryDto query, boolean recycle) {
        LambdaQueryWrapper<SurveyInfo> lqw = Wrappers.lambdaQuery();
        // 回收站仅查已软删，列表排除已软删
        if (recycle) {
            lqw.eq(SurveyInfo::getStatus, SurveyStatusEnum.DELETED.getCode());
        } else {
            lqw.ne(SurveyInfo::getStatus, SurveyStatusEnum.DELETED.getCode());
        }
        if (query != null) {
            if (!recycle) {
                lqw.eq(query.getStatus() != null, SurveyInfo::getStatus, query.getStatus());
            }
            lqw.like(StringUtils.isNotBlank(query.getTitle()), SurveyInfo::getTitle, query.getTitle());
            if (StringUtils.isNotBlank(query.getKeyword())) {
                String keyword = query.getKeyword().trim();
                lqw.and(w -> w.like(SurveyInfo::getTitle, keyword)
                    .or().apply("CAST(id AS CHAR) LIKE CONCAT('%', {0}, '%')", keyword));
            }
            lqw.eq(query.getSurveyType() != null, SurveyInfo::getSurveyType, query.getSurveyType());
            lqw.eq(query.getBelongScope() != null, SurveyInfo::getBelongScope, query.getBelongScope());
            lqw.eq(query.getDeptId() != null, SurveyInfo::getDeptId, query.getDeptId());
            lqw.eq(query.getCreateTime() != null, SurveyInfo::getCreateTime, query.getCreateTime());
            lqw.ge(query.getCreateTimeStart() != null, SurveyInfo::getCreateTime, query.getCreateTimeStart());
            lqw.le(query.getCreateTimeEnd() != null, SurveyInfo::getCreateTime, query.getCreateTimeEnd());
            // 支持语言过滤：匹配最新有效版本（已生效/已替代/已下线）的 support_langs
            if (query.getSupportLang() != null) {
                lqw.exists("select 1 from survey_version sv where sv.survey_id = survey_info.id"
                        + " and sv.status in (2, 4, 5)"
                        + " and sv.version_no = (select max(sv2.version_no) from survey_version sv2"
                        + " where sv2.survey_id = survey_info.id and sv2.status in (2, 4, 5))"
                        + " and json_contains(sv.support_langs, {0})",
                    String.valueOf(query.getSupportLang()));
            }
        }
        if (recycle) {
            // 回收站按删除时间倒序，列表按排序号/创建时间
            lqw.orderByDesc(SurveyInfo::getDelTime);
        } else {
            lqw.orderByAsc(SurveyInfo::getSortOrder).orderByDesc(SurveyInfo::getCreateTime);
        }
        return lqw;
    }
}
