package org.dromara.survey.survey.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.survey.domain.dto.SurveyCreateResultDto;
import org.dromara.survey.survey.domain.dto.SurveyDetailDto;
import org.dromara.survey.survey.domain.dto.SurveyDto;
import org.dromara.survey.survey.domain.dto.SurveyQueryDto;
import org.dromara.survey.survey.domain.dto.SurveySaveDto;
import org.dromara.survey.survey.domain.dto.SurveyVersionDto;

import java.util.List;

/**
 * 问卷管理 Service（问卷域）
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
     * 查询问卷详情（含当前生效版本摘要）
     *
     * @param id 问卷ID
     * @return 问卷详情 DTO
     */
    SurveyDetailDto detail(Long id);

    /**
     * 查询问卷详情（含查看版本与题目、逻辑规则）
     *
     * @param id        问卷ID
     * @param versionId 查看版本ID（可选；缺省取生效版本，否则取最新版本）
     * @return 问卷详情 DTO
     */
    SurveyDetailDto detail(Long id, Long versionId);

    /**
     * 查询问卷版本列表（按版本号倒序，排除已删除版本）
     *
     * @param surveyId 问卷ID
     * @return 版本 DTO 列表
     */
    List<SurveyVersionDto> listVersions(Long surveyId);

    /**
     * 新建问卷（自动创建 V1 草稿版本）
     *
     * @param dto 问卷信息与 V1 默认设置
     * @return 新建结果（问卷ID / 版本ID / 版本号）
     */
    SurveyCreateResultDto create(SurveySaveDto dto);

    /**
     * 修改问卷基本信息/审批流
     *
     * @param dto 问卷信息
     */
    void update(SurveySaveDto dto);

    /**
     * 软删问卷（进入回收站）；存在生效版本、答卷或审批中实例时拒绝
     *
     * @param ids 问卷ID集合
     */
    void delete(List<Long> ids);

    /**
     * 基于任意历史版本（缺省取最新版本）创建新草稿版本：
     * 深拷贝版本设置、题目关系行（共享 question_id）、逻辑规则、版本级文案
     *
     * @param surveyId        问卷ID
     * @param sourceVersionId 源版本ID，可为空（取最新版本；无历史版本时创建空草稿）
     * @return 新版本信息
     */
    SurveyCreateResultDto createVersion(Long surveyId, Long sourceVersionId);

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
