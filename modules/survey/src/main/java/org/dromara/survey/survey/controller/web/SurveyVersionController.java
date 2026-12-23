package org.dromara.survey.survey.controller.web;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.idempotent.annotation.RepeatSubmit;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.web.core.BaseController;
import org.dromara.survey.survey.domain.vo.LogicRuleListVo;
import org.dromara.survey.survey.domain.vo.LogicRuleSaveRequestVo;
import org.dromara.survey.survey.domain.vo.LogicRuleVo;
import org.dromara.survey.survey.domain.vo.MissingTranslationVo;
import org.dromara.survey.survey.domain.vo.SurveyLangsSaveVo;
import org.dromara.survey.survey.domain.vo.SurveyPreviewVo;
import org.dromara.survey.survey.domain.vo.SurveyTextVo;
import org.dromara.survey.survey.domain.vo.SurveyVersionUpdateVo;
import org.dromara.survey.survey.converter.SurveyConverter;
import org.dromara.survey.survey.service.ISurveyTextService;
import org.dromara.survey.survey.service.ISurveyVersionService;
import org.dromara.survey.survey.domain.dto.LogicRuleDto;
import org.dromara.survey.survey.domain.dto.LogicRuleSaveDto;
import org.dromara.survey.survey.domain.dto.SurveyTextDto;
import org.dromara.survey.survey.domain.dto.SurveyVersionUpdateDto;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 问卷版本设置与逻辑规则管理
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/web/survey/version")
public class SurveyVersionController extends BaseController {

    private final ISurveyVersionService surveyVersionService;
    private final ISurveyTextService surveyTextService;

    /**
     * 修改版本设置（仅草稿/已驳回版本可编辑）
     *
     * @param versionId 版本ID
     * @param reqVo     版本设置
     */
    @SaCheckPermission("survey:manage:edit")
    @Log(title = "问卷版本", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/{versionId}")
    public R<Void> update(@NotNull(message = "版本ID不能为空") @PathVariable Long versionId,
                          @Validated @RequestBody SurveyVersionUpdateVo reqVo) {
        SurveyVersionUpdateDto dto = SurveyConverter.toVersionUpdateDto(reqVo);
        dto.setId(versionId);
        surveyVersionService.update(dto);
        return R.ok();
    }

    /**
     * 查询版本逻辑规则（设计器回显）
     *
     * @param versionId 版本ID
     */
    @SaCheckPermission("survey:manage:list")
    @GetMapping("/{versionId}/logic-rules")
    public R<LogicRuleListVo> listLogicRules(@NotNull(message = "版本ID不能为空") @PathVariable Long versionId) {
        List<LogicRuleDto> rules = surveyVersionService.listLogicRules(versionId);
        LogicRuleListVo vo = new LogicRuleListVo();
        vo.setRules(SurveyConverter.toLogicRuleVoList(rules));
        return R.ok(vo);
    }

    /**
     * 全量保存版本逻辑规则（仅草稿/已驳回版本可写）
     *
     * @param versionId 版本ID
     * @param reqVo     规则列表（{rules:[]}；空数组表示清空）
     */
    @SaCheckPermission("survey:manage:edit")
    @Log(title = "问卷逻辑规则", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/{versionId}/logic-rules")
    public R<Map<String, Integer>> saveLogicRules(@NotNull(message = "版本ID不能为空") @PathVariable Long versionId,
                                                  @RequestBody LogicRuleSaveRequestVo reqVo) {
        if (reqVo == null || reqVo.getRules() == null) {
            throw new org.dromara.common.core.exception.ServiceException("逻辑规则列表不能为空（清空请传空数组）");
        }
        List<LogicRuleSaveDto> dtoList = SurveyConverter.toLogicRuleSaveDtoList(reqVo.getRules());
        surveyVersionService.saveLogicRules(versionId, dtoList);
        Map<String, Integer> result = new LinkedHashMap<>();
        result.put("count", dtoList.size());
        return R.ok(result);
    }

    /**
     * 版本详情（设计器加载 / 编辑回显：版本设置 + 全部未删除题目 + 逻辑规则）
     */
    @SaCheckPermission("survey:manage:list")
    @GetMapping("/{versionId}")
    public R<SurveyPreviewVo> detail(@NotNull(message = "版本ID不能为空") @PathVariable Long versionId) {
        return R.ok(SurveyConverter.toPreviewVo(surveyVersionService.detail(versionId)));
    }

    /**
     * 版本只读预览
     */
    @SaCheckPermission("survey:manage:list")
    @GetMapping("/{versionId}/preview")
    public R<SurveyPreviewVo> preview(@NotNull(message = "版本ID不能为空") @PathVariable Long versionId) {
        return R.ok(SurveyConverter.toPreviewVo(surveyVersionService.preview(versionId)));
    }

    /**
     * 查询版本全部翻译（统一视图 bizType 1..8）
     */
    @SaCheckPermission("survey:manage:list")
    @GetMapping("/{versionId}/texts")
    public R<List<SurveyTextVo>> listTexts(@NotNull(message = "版本ID不能为空") @PathVariable Long versionId) {
        return R.ok(SurveyConverter.toTextVoList(surveyTextService.listTexts(versionId)));
    }

    /**
     * 批量保存/更新翻译
     */
    @SaCheckPermission("survey:manage:edit")
    @Log(title = "问卷翻译", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/{versionId}/texts")
    public R<Void> saveTexts(@NotNull(message = "版本ID不能为空") @PathVariable Long versionId,
                             @RequestBody List<SurveyTextVo> reqVoList) {
        List<SurveyTextDto> dtoList = SurveyConverter.toTextDtoList(reqVoList);
        surveyTextService.saveTexts(versionId, dtoList);
        return R.ok();
    }

    /**
     * 保存版本语言配置（强制题目译文完整性校验）
     */
    @SaCheckPermission("survey:manage:edit")
    @Log(title = "问卷多语言", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/{versionId}/langs")
    public R<Void> saveLangs(@NotNull(message = "版本ID不能为空") @PathVariable Long versionId,
                             @Validated @RequestBody SurveyLangsSaveVo reqVo) {
        surveyTextService.saveLangs(versionId, reqVo.getDefaultLang(), reqVo.getSupportLangs());
        return R.ok();
    }

    /**
     * 预检题目译文完整性
     */
    @SaCheckPermission("survey:manage:list")
    @GetMapping("/{versionId}/texts/validate")
    public R<List<MissingTranslationVo>> validateTexts(@NotNull(message = "版本ID不能为空") @PathVariable Long versionId,
                                                       @RequestParam(required = false) List<Integer> langs) {
        return R.ok(SurveyConverter.toMissingVoList(surveyTextService.validate(versionId, langs)));
    }
}
