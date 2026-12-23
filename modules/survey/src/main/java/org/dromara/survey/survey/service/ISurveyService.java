package org.dromara.survey.survey.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.survey.domain.dto.SurveyDeleteResultDto;
import org.dromara.survey.survey.domain.dto.SurveyDetailDto;
import org.dromara.survey.survey.domain.dto.SurveyDto;
import org.dromara.survey.survey.domain.dto.SurveyQueryDto;
import org.dromara.survey.survey.domain.dto.SurveySaveDto;

import java.util.List;

/**
 * 问卷管理 Service（问卷域：仅维护 survey_info 表）
 * <p>Service 层入参/出参统一使用 DTO，不感知 VO 与 Web 分页封装（TableDataInfo / R）。</p>
 */
public interface ISurveyService {

    /**
     * 分页查询问卷列表（默认排除已删除、回收站数据）
     *
     * @param query     查询条件 DTO
     * @param pageQuery 分页参数
     * @return 问卷分页（元素为 DTO）
     */
    Page<SurveyDto> page(SurveyQueryDto query, PageQuery pageQuery);

    /**
     * 查询全部未删除问卷（按ID倒序；开放平台等场景使用）
     */
    List<SurveyDto> listAll();

    /**
     * 查询问卷详情（含当前生效版本摘要）
     *
     * @param id 问卷ID
     * @return 问卷详情 DTO
     */
    SurveyDetailDto detail(Long id);

    /**
     * 查询问卷详情（仅返回最新已审批通过版本的设置、题目与逻辑规则）
     *
     * @param id        问卷ID
     * @param versionId 兼容保留参数（详情始终返回最新已审批通过版本）
     * @return 问卷详情 DTO
     */
    SurveyDetailDto detail(Long id, Long versionId);

    /**
     * 新建问卷基础信息（不创建版本；来源模板信息可选）
     *
     * @param dto                     问卷信息
     * @param sourceTemplateId        来源模板ID（仅溯源）
     * @param sourceTemplateVersionNo 来源模板版本号
     * @return 新建后的问卷 DTO
     */
    SurveyDto createBasic(SurveySaveDto dto, Long sourceTemplateId, Integer sourceTemplateVersionNo);

    /**
     * 修改问卷基本信息/审批流
     *
     * @param dto 问卷信息
     */
    void update(SurveySaveDto dto);

    /**
     * 软删问卷（进入回收站）；存在应答数据、生效版本或审批中实例时失败并返回结果
     *
     * @param ids 问卷ID集合
     * @return 删除结果（失败时包含已回收数据数量）
     */
    SurveyDeleteResultDto delete(List<Long> ids);

    /**
     * 查询问卷基本信息（不过滤已删除，由调用方按 status 判定）；不存在时抛出异常
     */
    SurveyDto getBasic(Long surveyId);

    /**
     * 查询问卷基本信息（不过滤已删除）；不存在时返回 null
     */
    SurveyDto findBasic(Long surveyId);

    /**
     * 刷新问卷已创建的最大版本号
     */
    void updateLatestVersionNo(Long surveyId, int latestVersionNo);

    /**
     * 同步问卷标题（版本标题为最新标题时回写问卷主表）
     */
    void updateTitle(Long surveyId, String title);

    /**
     * 无生效版本时问卷状态置为待审批
     */
    void markPendingApprovalIfNoActiveVersion(Long surveyId);

    /**
     * 无生效版本时问卷状态恢复草稿
     */
    void markDraftIfNoActiveVersion(Long surveyId);

    /**
     * 版本生效：问卷置为已发布并记录生效版本指针
     */
    void publishVersion(Long surveyId, Long versionId, Integer versionNo, String title);

    /**
     * 统计引用指定模板的问卷数
     */
    long countBySourceTemplateId(Long templateId);

    /**
     * 回收站分页（仅已软删且 30 天内）
     */
    Page<SurveyDto> recyclePage(SurveyQueryDto query, PageQuery pageQuery);

    /**
     * 从回收站恢复问卷
     */
    void restore(List<Long> ids);

    /**
     * 彻底删除回收站问卷（需传问卷名称确认）
     */
    void purge(List<Long> ids, String confirmTitle);
}
