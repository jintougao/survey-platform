package org.dromara.survey.survey.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.survey.domain.dto.SurveyTemplateDto;
import org.dromara.survey.survey.domain.dto.SurveyTemplateSnapshotDto;
import org.dromara.survey.survey.domain.dto.SurveyTemplateVersionCreateDto;
import org.dromara.survey.survey.domain.dto.SurveyTemplateVersionDto;
import org.dromara.survey.survey.domain.dto.SurveyTemplateVersionQuestionDto;

import java.util.List;

/**
 * 问卷模板服务
 */
public interface ISurveyTemplateService {

    /**
     * 分页查询模板列表（排除已删除）
     */
    Page<SurveyTemplateDto> page(SurveyTemplateDto query, PageQuery pageQuery);

    /**
     * 查询模板详情
     */
    SurveyTemplateDto get(Long id);

    /**
     * 新建模板（同时创建 V1 草稿版本）
     */
    Long save(SurveyTemplateDto dto);

    /**
     * 修改模板基础信息
     */
    void update(SurveyTemplateDto dto);

    /**
     * 删除模板（被问卷引用时不允许删除）
     */
    void remove(List<Long> ids);

    /**
     * 启用模板
     */
    void enable(Long id);

    /**
     * 停用模板
     */
    void disable(Long id);

    /**
     * 查询模板版本列表
     */
    List<SurveyTemplateVersionDto> listVersions(Long templateId);

    /**
     * 模板版本详情（版本设置/布局）
     */
    SurveyTemplateVersionDto getVersion(Long versionId);

    /**
     * 按模板ID解析版本：versionId 为空时取模板当前启用版本，无启用版本时取最新未删除版本
     */
    SurveyTemplateVersionDto resolveVersion(Long templateId, Long versionId);

    /**
     * 查询模板版本题目列表（含题目库内容）
     */
    List<SurveyTemplateVersionQuestionDto> listTemplateQuestions(Long versionId);

    /**
     * 启用指定模板版本（版本须属于该模板）
     */
    void enableVersion(Long templateId, Long versionId);

    /**
     * 另存为新模板版本（复制指定来源版本的关系行、共享题目库内容；可切换启用指针）
     *
     * @param templateId 模板ID
     * @param dto        新版本参数
     * @return 新模板版本ID
     */
    Long createVersion(Long templateId, SurveyTemplateVersionCreateDto dto);

    /**
     * 解析并校验可引用的模板版本快照（启用模板 + 启用版本 + 可见性 + 题目可用性），
     * 返回模板版本布局、题目与逻辑规则，供问卷域创建问卷使用
     *
     * @param templateVersionId 模板版本ID
     * @return 模板版本快照
     */
    SurveyTemplateSnapshotDto resolveSnapshot(Long templateVersionId);

}
