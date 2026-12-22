package org.dromara.survey.survey.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.survey.service.dto.FromTemplateDto;
import org.dromara.survey.survey.service.dto.SurveyCreateResultDto;
import org.dromara.survey.survey.service.dto.SurveyTemplateDto;
import org.dromara.survey.survey.service.dto.SurveyTemplateVersionCreateDto;
import org.dromara.survey.survey.service.dto.SurveyTemplateVersionDto;
import org.dromara.survey.survey.service.dto.SurveyTemplateVersionQuestionDto;

import java.util.List;

/**
 * 问卷模板服务
 */
public interface ISurveyTemplateService {

    Page<SurveyTemplateDto> page(SurveyTemplateDto query, PageQuery pageQuery);

    SurveyTemplateDto get(Long id);

    Long save(SurveyTemplateDto dto);

    void update(SurveyTemplateDto dto);

    void remove(List<Long> ids);

    void enable(Long id);

    void disable(Long id);

    List<SurveyTemplateVersionDto> listVersions(Long templateId);

    /** 模板版本详情（版本设置/布局） */
    SurveyTemplateVersionDto getVersion(Long versionId);

    List<SurveyTemplateVersionQuestionDto> listTemplateQuestions(Long versionId);

    void enableVersion(Long versionId);

    /**
     * 另存为新模板版本（复制指定来源版本的关系行、共享题目库内容；可切换启用指针）
     *
     * @param templateId 模板ID
     * @param dto        新版本参数
     * @return 新模板版本ID
     */
    Long createVersion(Long templateId, SurveyTemplateVersionCreateDto dto);

    /** 引用模板创建问卷（复制模板题目关系行到问卷版本） */
    SurveyCreateResultDto fromTemplate(FromTemplateDto dto);
}
