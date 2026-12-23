package org.dromara.survey.survey.service;

import org.dromara.survey.survey.domain.dto.LogicRuleDto;
import org.dromara.survey.survey.domain.dto.LogicRuleSaveDto;
import org.dromara.survey.survey.domain.dto.SurveyPreviewDto;
import org.dromara.survey.survey.domain.dto.SurveyVersionUpdateDto;

import java.util.List;

/**
 * 问卷版本设置与逻辑规则 Service（问卷域）
 */
public interface ISurveyVersionService {

    /**
     * 修改版本设置（仅草稿/已驳回版本可编辑；含语言配置完整性校验）
     *
     * @param dto 版本设置 DTO（id 为版本ID）
     */
    void update(SurveyVersionUpdateDto dto);

    /**
     * 查询版本逻辑规则
     *
     * @param versionId 版本ID
     * @return 规则 DTO 列表（按规则类型、ID 升序）
     */
    List<LogicRuleDto> listLogicRules(Long versionId);

    /**
     * 全量保存版本逻辑规则（仅草稿/已驳回版本；配置态冲突校验；同步 logic_flag）
     *
     * @param versionId 版本ID
     * @param rules     规则列表（空列表表示清空）
     */
    void saveLogicRules(Long versionId, List<LogicRuleSaveDto> rules);

    /**
     * 提交审批前只读校验（《问卷题目架构设计》§5.2 / §5.16）
     * <p>校验版本设置（limit_scope=3 须配置 biz_key_type 等）、题目 rule_json 定义期约束、
     * 以及逻辑规则配置态冲突；不修改数据，不校验译文（译文门禁由提交审批流程单独校验）。</p>
     *
     * @param versionId 版本ID
     */
    void validateForSubmit(Long versionId);

    /**
     * 版本详情（版本设置 + 全部未删除题目 + 逻辑规则；设计器加载/编辑回显）
     *
     * @param versionId 版本ID
     * @return 版本详情 DTO
     */
    SurveyPreviewDto detail(Long versionId);

    /**
     * 版本只读预览（版本设置 + 启用题目 + 逻辑规则）
     *
     * @param versionId 版本ID
     * @return 预览 DTO
     */
    SurveyPreviewDto preview(Long versionId);
}
