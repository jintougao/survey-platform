package org.dromara.survey.survey.controller.web;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.idempotent.annotation.RepeatSubmit;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.survey.survey.domain.vo.QuestionBatchSaveResultVo;
import org.dromara.survey.survey.domain.vo.QuestionBatchSaveVo;
import org.dromara.survey.survey.domain.vo.SurveyTemplateDetailVo;
import org.dromara.survey.survey.domain.vo.SurveyTemplateReqVo;
import org.dromara.survey.survey.domain.vo.SurveyTemplateTagVo;
import org.dromara.survey.survey.domain.vo.SurveyTemplateVersionCreateVo;
import org.dromara.survey.survey.domain.vo.SurveyTemplateVo;
import org.dromara.survey.survey.domain.vo.SurveyTemplateVersionQuestionVo;
import org.dromara.survey.survey.domain.vo.SurveyTemplateVersionVo;
import org.dromara.survey.survey.converter.SurveyConverter;
import org.dromara.survey.survey.converter.SurveyTemplateConverter;
import org.dromara.survey.survey.service.ISurveyTemplateQuestionService;
import org.dromara.survey.survey.service.ISurveyTemplateService;
import org.dromara.survey.survey.domain.dto.LogicRuleDto;
import org.dromara.survey.survey.domain.dto.QuestionBatchSaveDto;
import org.dromara.survey.survey.domain.dto.QuestionBatchSaveResultDto;
import org.dromara.survey.survey.domain.dto.SurveyTemplateDto;
import org.dromara.survey.survey.domain.dto.SurveyTemplateVersionDto;
import org.dromara.survey.survey.domain.dto.SurveyTemplateVersionQuestionDto;
import org.dromara.survey.support.crud.VoConverter;
import org.dromara.system.domain.bo.SysDictDataBo;
import org.dromara.system.domain.vo.SysDictDataVo;
import org.dromara.system.service.ISysDictDataService;
import org.dromara.system.service.ISysDictTypeService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

/**
 * 问卷模板管理
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/web/survey/template")
public class SurveyTemplateController extends BaseController {

    private static final String TEMPLATE_TAG_DICT_TYPE = "survey_template_tag";

    private final ISurveyTemplateService templateService;
    private final ISurveyTemplateQuestionService templateQuestionService;
    private final ISysDictDataService dictDataService;
    private final ISysDictTypeService dictTypeService;

    /**
     * 获取模板标签字典列表（系统字典 survey_template_tag）
     */
    @SaCheckPermission("survey:template:list")
    @GetMapping("/tags")
    public R<List<SysDictDataVo>> tags() {
        List<SysDictDataVo> tags = dictTypeService.selectDictDataByType(TEMPLATE_TAG_DICT_TYPE);
        return R.ok(tags == null ? List.of() : tags);
    }

    /**
     * 新增模板标签（写入系统字典 survey_template_tag）
     */
    @SaCheckPermission("survey:template:edit")
    @Log(title = "模板标签", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping("/tags")
    public R<Void> addTag(@Validated @RequestBody SurveyTemplateTagVo reqVo) {
        String dictLabel = reqVo.getDictLabel().trim();
        SysDictDataBo bo = new SysDictDataBo();
        bo.setDictType(TEMPLATE_TAG_DICT_TYPE);
        bo.setDictLabel(dictLabel);
        String dictValue = StringUtils.isBlank(reqVo.getDictValue()) ? dictLabel : reqVo.getDictValue().trim();
        bo.setDictValue(dictValue);
        bo.setDictSort(reqVo.getDictSort() == null ? 0 : reqVo.getDictSort());
        bo.setIsDefault("N");
        bo.setRemark(reqVo.getRemark());
        if (!dictDataService.checkDictDataUnique(bo)) {
            return R.fail("模板标签'" + dictLabel + "'已存在");
        }
        dictDataService.insertDictData(bo);
        return R.ok();
    }

    /**
     * 删除模板标签（仅允许删除 survey_template_tag 字典数据）
     */
    @SaCheckPermission("survey:template:edit")
    @Log(title = "模板标签", businessType = BusinessType.DELETE)
    @RepeatSubmit()
    @DeleteMapping("/tags/{ids}")
    public R<Void> removeTags(@PathVariable("ids") List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return R.ok();
        }
        List<Long> tagIds = new ArrayList<>();
        for (Long id : ids) {
            SysDictDataVo tag = dictDataService.selectDictDataById(id);
            if (tag != null && TEMPLATE_TAG_DICT_TYPE.equals(tag.getDictType())) {
                tagIds.add(id);
            }
        }
        if (!tagIds.isEmpty()) {
            dictDataService.deleteDictDataByIds(tagIds);
        }
        return R.ok();
    }

    /**
     * 分页查询问卷模板列表（支持模板名称 / 标签 / 创建人 / 状态 / 更新时间筛选）
     */
    @SaCheckPermission("survey:template:list")
    @GetMapping("/page")
    public TableDataInfo<SurveyTemplateVo> page(@Validated SurveyTemplateReqVo reqVo, PageQuery pageQuery) {
        Page<SurveyTemplateDto> page = templateService.page(VoConverter.toDto(reqVo, SurveyTemplateDto.class), pageQuery);
        return TableDataInfo.build(page.convert(dto -> VoConverter.toVo(dto, SurveyTemplateVo.class)));
    }

    /**
     * 查询问卷模板详情（含当前启用版本的题目与逻辑规则；可传 versionId 查看指定版本）
     */
    @SaCheckPermission("survey:template:list")
    @GetMapping("/{id}")
    public R<SurveyTemplateDetailVo> detail(@PathVariable Long id,
                                            @RequestParam(required = false) Long versionId) {
        SurveyTemplateDto template = templateService.get(id);
        SurveyTemplateVersionDto version = templateService.resolveVersion(id, versionId);
        List<SurveyTemplateVersionQuestionDto> questions = templateService.listTemplateQuestions(version.getId());
        List<LogicRuleDto> logicRules = templateQuestionService.listLogicRules(version.getId());
        return R.ok(SurveyTemplateConverter.toTemplateDetailVo(template, version, questions, logicRules));
    }

    /**
     * 新建问卷模板（仅创建模版基础信息，模版题目调整需单独调用模板设计接口）
     */
    @SaCheckPermission("survey:template:add")
    @Log(title = "问卷模板", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping("")
    public R<Long> add(@Validated @RequestBody SurveyTemplateVo reqVo) {
        return R.ok(templateService.save(VoConverter.toDto(reqVo, SurveyTemplateDto.class)));
    }

    /**
     * 修改问卷模板基础信息
     */
    @SaCheckPermission("survey:template:edit")
    @Log(title = "问卷模板", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("")
    public R<Void> edit(@Validated @RequestBody SurveyTemplateVo reqVo) {
        templateService.update(VoConverter.toDto(reqVo, SurveyTemplateDto.class));
        return R.ok();
    }

    /**
     * 删除问卷模板（逻辑删除）
     */
    @SaCheckPermission("survey:template:remove")
    @Log(title = "问卷模板", businessType = BusinessType.DELETE)
    @RepeatSubmit()
    @DeleteMapping("/{ids}")
    public R<Void> remove(@PathVariable List<Long> ids) {
        templateService.remove(ids);
        return R.ok();
    }

    /**
     * 查询指定模板的版本列表，忽略，前端暂时用不到
     */
    @SaCheckPermission("survey:template:list")
    @GetMapping("/{id}/versions")
    public R<List<SurveyTemplateVersionVo>> versions(@PathVariable Long id) {
        return R.ok(VoConverter.toVoList(templateService.listVersions(id), SurveyTemplateVersionVo.class));
    }

    /**
     * 查询模板当前启用版本的题目列表
     * 问卷设计页面，通过此接口获取模版题目列表信息
     * （含题目库内容；versionId暂时用不到， 用于查看指定版本，）
     */
    @SaCheckPermission("survey:template:list")
    @GetMapping("/{id}/questions")
    public R<List<SurveyTemplateVersionQuestionVo>> versionQuestions(@PathVariable Long id, @RequestParam(required = false) Long versionId) {
        SurveyTemplateVersionDto version = templateService.resolveVersion(id, versionId);
        return R.ok(VoConverter.toVoList(templateService.listTemplateQuestions(version.getId()),
            SurveyTemplateVersionQuestionVo.class));
    }

    /**
     * 启用指定的模板版本（按模板ID定位，版本须属于该模板）
     */
    @SaCheckPermission("survey:template:enable")
    @Log(title = "问卷模板管理", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/versions/{versionId}/enable")
    public R<Void> enableVersion(@PathVariable Long id, @PathVariable Long versionId) {
        templateService.enableVersion(id, versionId);
        return R.ok();
    }

    /**
     * 启用问卷模板
     */
    @SaCheckPermission("survey:template:enable")
    @Log(title = "问卷模板管理", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/enable")
    public R<Void> enable(@PathVariable Long id) {
        templateService.enable(id);
        return R.ok();
    }

    /**
     * 停用问卷模板
     */
    @SaCheckPermission("survey:template:enable")
    @Log(title = "问卷模板管理", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/disable")
    public R<Void> disable(@PathVariable Long id) {
        templateService.disable(id);
        return R.ok();
    }

    //引用问卷模板创建问卷
    /*@SaCheckPermission("survey:template:use")
    @Log(title = "问卷模板", businessType = BusinessType.INSERT)
    @PostMapping("/from-template")
    public R<SurveyCreateResultVo> fromTemplate(@RequestBody FromTemplateDto dto) {
        return R.ok(SurveyConverter.toCreateResultVo(templateService.fromTemplate(dto)));
    }*/

    /**
     * 修改模板版本设置（按模板ID定位启用版本；可传 versionId 指定版本）
     */
    @SaCheckPermission("survey:template:edit")
    @Log(title = "模板版本", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/{id}/settings")
    public R<Void> updateVersion(@PathVariable Long id,
                                 @RequestParam(required = false) Long versionId,
                                 @Validated @RequestBody SurveyTemplateVersionVo reqVo) {
        templateQuestionService.updateVersionSettings(id, versionId, SurveyTemplateConverter.toVersionSettingsDto(reqVo));
        return R.ok();
    }

    /**
     * 基于历史模板版本另存为新版本（复制关系行、共享题目库内容；可切换启用指针）
     */
    @SaCheckPermission("survey:template:edit")
    @Log(title = "模板版本", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping("/{id}/versions")
    public R<Long> createVersion(@PathVariable Long id,
                                 @Validated @RequestBody SurveyTemplateVersionCreateVo reqVo) {
        return R.ok(templateService.createVersion(id, SurveyTemplateConverter.toCreateDto(reqVo)));
    }

    /**
     * 模版设计-批量配置模版题目（同一事务批量新增/修改题目 + 保存题目间逻辑关系）
     */
    @SaCheckPermission("survey:template:edit")
    @Log(title = "模版设计-配置模版题目", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @RequestMapping(value = "/{templateId}/questions/batch", method = {RequestMethod.POST, RequestMethod.PUT})
    public R<QuestionBatchSaveResultVo> batchSaveQuestions(@PathVariable Long templateId,
                                                           @RequestParam(required = false) Long versionId,
                                                           @Validated @RequestBody QuestionBatchSaveVo reqVo) {
        QuestionBatchSaveDto dto = SurveyConverter.toQuestionBatchSaveDto(reqVo);
        QuestionBatchSaveResultDto result = templateQuestionService.batchSave(templateId, versionId, dto);
        return R.ok(SurveyConverter.toQuestionBatchSaveResultVo(result));
    }

    /**
     * 模板题目删除（按模板ID定位模板启用版本；软删关系行，题目库行无其它有效引用时物理删除）
     */
    @SaCheckPermission("survey:template:edit")
    @Log(title = "模板题目", businessType = BusinessType.DELETE)
    @RepeatSubmit()
    @DeleteMapping("/{templateId}/questions/{questionIds}")
    public R<Void> removeQuestions(@PathVariable Long templateId,
                                   @RequestParam(required = false) Long versionId,
                                   @PathVariable("questionIds") List<Long> questionIds) {
        templateQuestionService.delete(templateId, versionId, questionIds);
        return R.ok();
    }
}
