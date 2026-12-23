package org.dromara.survey.survey.controller.web;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.idempotent.annotation.RepeatSubmit;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.survey.survey.domain.vo.QuestionSaveResultVo;
import org.dromara.survey.survey.domain.vo.QuestionSaveVo;
import org.dromara.survey.survey.domain.vo.SurveyCreateResultVo;
import org.dromara.survey.survey.domain.vo.SurveyTemplateVersionCreateVo;
import org.dromara.survey.survey.domain.vo.SurveyTemplateVersionDetailVo;
import org.dromara.survey.survey.domain.vo.SurveyTemplateVo;
import org.dromara.survey.survey.domain.vo.SurveyTemplateVersionQuestionVo;
import org.dromara.survey.survey.domain.vo.SurveyTemplateVersionVo;
import org.dromara.survey.survey.converter.SurveyConverter;
import org.dromara.survey.survey.converter.SurveyTemplateConverter;
import org.dromara.survey.survey.service.ISurveyTemplateQuestionService;
import org.dromara.survey.survey.service.ISurveyTemplateService;
import org.dromara.survey.survey.domain.dto.FromTemplateDto;
import org.dromara.survey.survey.domain.dto.QuestionSaveDto;
import org.dromara.survey.survey.domain.dto.QuestionSaveResultDto;
import org.dromara.survey.survey.domain.dto.SurveyTemplateDto;
import org.dromara.survey.support.crud.VoConverter;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 问卷模板管理
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/web/survey/template")
public class SurveyTemplateController extends BaseController {

    private final ISurveyTemplateService templateService;
    private final ISurveyTemplateQuestionService templateQuestionService;

    /**
     * 分页查询问卷模板列表
     */
    @SaCheckPermission("survey:template:list")
    @GetMapping("/page")
    public TableDataInfo<SurveyTemplateVo> page(SurveyTemplateVo reqVo, PageQuery pageQuery) {
        Page<SurveyTemplateDto> page = templateService.page(VoConverter.toDto(reqVo, SurveyTemplateDto.class), pageQuery);
        return TableDataInfo.build(page.convert(dto -> VoConverter.toVo(dto, SurveyTemplateVo.class)));
    }

    /**
     * 查询问卷模板详情
     */
    @SaCheckPermission("survey:template:list")
    @GetMapping("/{id}")
    public R<SurveyTemplateVo> detail(@PathVariable Long id) {
        return R.ok(VoConverter.toVo(templateService.get(id), SurveyTemplateVo.class));
    }

    /**
     * 新建问卷模板（同时初始化 V1 草稿版本）
     */
    @SaCheckPermission("survey:template:add")
    @Log(title = "问卷模板", businessType = BusinessType.INSERT)
    @PostMapping("")
    public R<Long> add(@RequestBody SurveyTemplateVo reqVo) {
        return R.ok(templateService.save(VoConverter.toDto(reqVo, SurveyTemplateDto.class)));
    }

    /**
     * 修改问卷模板基础信息
     */
    @SaCheckPermission("survey:template:edit")
    @Log(title = "问卷模板", businessType = BusinessType.UPDATE)
    @PutMapping("")
    public R<Void> edit(@RequestBody SurveyTemplateVo reqVo) {
        templateService.update(VoConverter.toDto(reqVo, SurveyTemplateDto.class));
        return R.ok();
    }

    /**
     * 删除问卷模板（逻辑删除，被问卷引用时拒绝）
     */
    @SaCheckPermission("survey:template:remove")
    @Log(title = "问卷模板", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public R<Void> remove(@PathVariable List<Long> ids) {
        templateService.remove(ids);
        return R.ok();
    }

    /**
     * 查询指定模板的版本列表
     */
    @SaCheckPermission("survey:template:list")
    @GetMapping("/{id}/versions")
    public R<List<SurveyTemplateVersionVo>> versions(@PathVariable Long id) {
        return R.ok(VoConverter.toVoList(templateService.listVersions(id), SurveyTemplateVersionVo.class));
    }

    /**
     * 查询模板版本的题目列表（含题目库内容）
     */
    @SaCheckPermission("survey:template:list")
    @GetMapping("/version/{versionId}")
    public R<List<SurveyTemplateVersionQuestionVo>> versionQuestions(@PathVariable Long versionId) {
        return R.ok(VoConverter.toVoList(templateService.listTemplateQuestions(versionId), SurveyTemplateVersionQuestionVo.class));
    }

    /**
     * 启用指定的模板版本
     */
    @SaCheckPermission("survey:template:enable")
    @PostMapping("/version/{versionId}/enable")
    public R<Void> enableVersion(@PathVariable Long versionId) {
        templateService.enableVersion(versionId);
        return R.ok();
    }

    /**
     * 启用问卷模板
     */
    @SaCheckPermission("survey:template:enable")
    @PostMapping("/{id}/enable")
    public R<Void> enable(@PathVariable Long id) {
        templateService.enable(id);
        return R.ok();
    }

    /**
     * 停用问卷模板
     */
    @SaCheckPermission("survey:template:enable")
    @PostMapping("/{id}/disable")
    public R<Void> disable(@PathVariable Long id) {
        templateService.disable(id);
        return R.ok();
    }

    /**
     * 引用问卷模板创建问卷
     */
    @SaCheckPermission("survey:template:use")
    @Log(title = "问卷模板", businessType = BusinessType.INSERT)
    @PostMapping("/from-template")
    public R<SurveyCreateResultVo> fromTemplate(@RequestBody FromTemplateDto dto) {
        return R.ok(SurveyConverter.toCreateResultVo(templateService.fromTemplate(dto)));
    }

    /**
     * 获取模板版本详情（含题目、layoutJson）
     */
    @SaCheckPermission("survey:template:list")
    @GetMapping("/version/{versionId}/detail")
    public R<SurveyTemplateVersionDetailVo> versionDetail(@PathVariable Long versionId) {
        return R.ok(SurveyTemplateConverter.toDetailVo(templateService.getVersion(versionId),
            templateService.listTemplateQuestions(versionId)));
    }

    /**
     * 修改模板版本设置
     */
    @SaCheckPermission("survey:template:edit")
    @Log(title = "模板版本", businessType = BusinessType.UPDATE)
    @PutMapping("/version/{versionId}")
    public R<Void> updateVersion(@PathVariable Long versionId, @RequestBody SurveyTemplateVersionVo reqVo) {
        templateQuestionService.updateVersionSettings(versionId, SurveyTemplateConverter.toVersionSettingsDto(reqVo));
        return R.ok();
    }

    /**
     * 基于历史模板版本另存为新版本（复制关系行、共享题目库内容；可切换启用指针）
     */
    @SaCheckPermission("survey:template:edit")
    @Log(title = "模板版本", businessType = BusinessType.INSERT)
    @PostMapping("/{id}/versions")
    public R<Long> createVersion(@PathVariable Long id,
                                 @RequestBody SurveyTemplateVersionCreateVo reqVo) {
        return R.ok(templateService.createVersion(id, SurveyTemplateConverter.toCreateDto(reqVo)));
    }

    /**
     * 模板题目新增（新建题目库行或引用已有启用题目，并插入模板版本题目关系行）
     */
    @SaCheckPermission("survey:template:edit")
    @Log(title = "模板题目", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping("/version/{versionId}/questions")
    public R<QuestionSaveResultVo> addQuestion(@PathVariable Long versionId,
                                               @Validated @RequestBody QuestionSaveVo reqVo) {
        QuestionSaveDto dto = SurveyConverter.toQuestionSaveDto(reqVo);
        QuestionSaveResultDto result = templateQuestionService.add(versionId, dto);
        return R.ok(SurveyConverter.toQuestionSaveResultVo(result));
    }

    /**
     * 模板题目修改/排序（卷内配置改关系行；题目内容按写时复制）
     */
    @SaCheckPermission("survey:template:edit")
    @Log(title = "模板题目", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/version/{versionId}/questions")
    public R<QuestionSaveResultVo> updateQuestion(@PathVariable Long versionId,
                                                  @Validated @RequestBody QuestionSaveVo reqVo) {
        QuestionSaveDto dto = SurveyConverter.toQuestionSaveDto(reqVo);
        QuestionSaveResultDto result = templateQuestionService.update(versionId, dto);
        return R.ok(SurveyConverter.toQuestionSaveResultVo(result));
    }

    /**
     * 模板题目删除（软删关系行，不删题目库行）
     */
    @SaCheckPermission("survey:template:edit")
    @Log(title = "模板题目", businessType = BusinessType.DELETE)
    @DeleteMapping("/version/{versionId}/questions/{questionIds}")
    public R<Void> removeQuestions(@PathVariable Long versionId,
                                   @PathVariable("questionIds") List<Long> questionIds) {
        templateQuestionService.delete(versionId, questionIds);
        return R.ok();
    }
}
