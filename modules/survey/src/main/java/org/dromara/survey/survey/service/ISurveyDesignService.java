package org.dromara.survey.survey.service;

import org.dromara.survey.survey.domain.dto.FromTemplateDto;
import org.dromara.survey.survey.domain.dto.LogicRuleDto;
import org.dromara.survey.survey.domain.dto.MissingTranslationDto;
import org.dromara.survey.survey.domain.dto.SurveyCreateResultDto;
import org.dromara.survey.survey.domain.dto.SurveyDesignSaveDto;
import org.dromara.survey.survey.domain.dto.SurveyPreviewDto;
import org.dromara.survey.survey.domain.dto.SurveySaveDto;
import org.dromara.survey.survey.domain.dto.SurveyVersionHistoryDto;
import org.dromara.survey.survey.domain.dto.SurveyVersionUpdateDto;

import java.util.List;

/**
 * 问卷设计应用服务（跨领域编排：问卷 + 版本 + 题目 + 翻译 + 审批）
 * <p>Controller 只依赖应用服务；各领域数据由对应领域 Service 维护，本服务不直接访问 Mapper。</p>
 */
public interface ISurveyDesignService {

    /**
     * 新建问卷（自动创建 V1 草稿版本；可选模板快照题目 + 批量初始题目）
     *
     * @param dto 问卷信息与 V1 默认设置
     * @return 新建结果（问卷ID / 版本ID / 版本号 / 题目数）
     */
    SurveyCreateResultDto createSurvey(SurveySaveDto dto);

    /**
     * 引用模板创建问卷（复制模板快照题目与逻辑规则到 V1 草稿版本）
     *
     * @param dto 模板版本与问卷基础信息
     * @return 新建结果
     */
    SurveyCreateResultDto createFromTemplate(FromTemplateDto dto);

    /**
     * 版本详情（设计器加载 / 编辑回显：问卷基本信息 + 版本设置 + 题目 + 逻辑规则 + 全部翻译）
     *
     * @param versionId 版本ID
     * @return 版本设计详情 DTO
     */
    SurveyPreviewDto detail(Long versionId);

    /**
     * 版本只读预览（仅启用题目；其余同详情）
     *
     * @param versionId 版本ID
     * @return 版本预览 DTO
     */
    SurveyPreviewDto preview(Long versionId);

    /**
     * 问卷历史版本列表（含版本设置、题目、逻辑规则、审批人与当前版本标识）
     *
     * @param surveyId 问卷ID
     * @return 版本历史 DTO 列表
     */
    List<SurveyVersionHistoryDto> listVersions(Long surveyId);

    /**
     * 查询版本逻辑规则（设计器回显）
     */
    List<LogicRuleDto> listLogicRules(Long versionId);

    /**
     * 预检题目译文完整性
     */
    List<MissingTranslationDto> validateTexts(Long versionId, List<Integer> langs);

    /**
     * 修改版本设置（仅草稿/已驳回版本可编辑）
     */
    void updateVersionSettings(SurveyVersionUpdateDto dto);

    /**
     * 保存设计（草稿）或发布（保存后提交审批）：
     * 存在草稿版本时更新草稿（仅草稿可更新；传 sourceVersionId 时按源版本重置内容）；
     * 无草稿版本时仅当无审批中版本（待审批/已驳回）才允许新建版本；
     * 随后按序保存版本外观/设置、题目与逻辑规则、全部翻译，publish=true 时提交审批
     *
     * @param surveyId        问卷ID
     * @param sourceVersionId 源版本ID（更新草稿时可空；新建时缺省取最新版本）
     * @param dto             设计保存入参
     * @return 版本信息（新建被阻塞时 success=false 并返回阻塞版本信息）
     */
    SurveyCreateResultDto saveDesign(Long surveyId, Long sourceVersionId, SurveyDesignSaveDto dto);
}
