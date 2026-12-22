package org.dromara.survey.integration.controller.web;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.survey.integration.controller.web.vo.SurveyEventRuleVo;
import org.dromara.survey.integration.controller.web.vo.SurveyOpenAppVo;
import org.dromara.survey.integration.controller.web.vo.SurveyWebhookConfigVo;
import org.dromara.survey.integration.service.IIntegrationService;
import org.dromara.survey.integration.service.dto.SurveyEventRuleDto;
import org.dromara.survey.integration.service.dto.SurveyOpenAppDto;
import org.dromara.survey.integration.service.dto.SurveyWebhookConfigDto;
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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 集成与开放管理
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/web/integration")
public class SurveyIntegrationController extends BaseController {

    private final IIntegrationService integrationService;

    @SaCheckPermission("survey:integration:list")
    @GetMapping("/overview")
    public R<Map<String, Object>> overview() {
        return R.ok(integrationService.overview());
    }

    @SaCheckPermission("survey:integration:list")
    @GetMapping("/open-app/page")
    public TableDataInfo<SurveyOpenAppVo> appPage(SurveyOpenAppVo reqVo, PageQuery pageQuery) {
        Page<SurveyOpenAppDto> page = integrationService.appPage(VoConverter.toDto(reqVo, SurveyOpenAppDto.class), pageQuery);
        return TableDataInfo.build(page.convert(dto -> VoConverter.toVo(dto, SurveyOpenAppVo.class)));
    }

    @SaCheckPermission("survey:integration:list")
    @Log(title = "开放平台应用", businessType = BusinessType.INSERT)
    @PostMapping("/open-app")
    public R<Long> addApp(@RequestBody SurveyOpenAppVo reqVo) {
        return R.ok(integrationService.saveApp(VoConverter.toDto(reqVo, SurveyOpenAppDto.class)));
    }

    @SaCheckPermission("survey:integration:edit")
    @Log(title = "开放平台应用", businessType = BusinessType.UPDATE)
    @PutMapping("/open-app")
    public R<Void> editApp(@RequestBody SurveyOpenAppVo reqVo) {
        integrationService.updateApp(VoConverter.toDto(reqVo, SurveyOpenAppDto.class));
        return R.ok();
    }

    @SaCheckPermission("survey:integration:edit")
    @Log(title = "开放平台应用", businessType = BusinessType.DELETE)
    @DeleteMapping("/open-app/{ids}")
    public R<Void> removeApps(@PathVariable List<Long> ids) {
        integrationService.removeApps(ids);
        return R.ok();
    }

    @SaCheckPermission("survey:integration:edit")
    @PostMapping("/open-app/{id}/rotate-secret")
    public R<String> rotateSecret(@PathVariable Long id) {
        return R.ok(integrationService.rotateSecret(id));
    }

    @SaCheckPermission("survey:integration:list")
    @GetMapping("/event-rule/page")
    public TableDataInfo<SurveyEventRuleVo> eventRulePage(SurveyEventRuleVo reqVo, PageQuery pageQuery) {
        Page<SurveyEventRuleDto> page = integrationService.eventRulePage(VoConverter.toDto(reqVo, SurveyEventRuleDto.class), pageQuery);
        return TableDataInfo.build(page.convert(dto -> VoConverter.toVo(dto, SurveyEventRuleVo.class)));
    }

    @SaCheckPermission("survey:integration:edit")
    @PostMapping("/event-rule")
    public R<Long> addEventRule(@RequestBody SurveyEventRuleVo reqVo) {
        return R.ok(integrationService.saveEventRule(VoConverter.toDto(reqVo, SurveyEventRuleDto.class)));
    }

    @SaCheckPermission("survey:integration:edit")
    @PutMapping("/event-rule")
    public R<Void> editEventRule(@RequestBody SurveyEventRuleVo reqVo) {
        integrationService.updateEventRule(VoConverter.toDto(reqVo, SurveyEventRuleDto.class));
        return R.ok();
    }

    @SaCheckPermission("survey:integration:edit")
    @DeleteMapping("/event-rule/{ids}")
    public R<Void> removeEventRules(@PathVariable List<Long> ids) {
        integrationService.removeEventRules(ids);
        return R.ok();
    }

    @SaCheckPermission("survey:integration:test")
    @PostMapping("/event-rule/{id}/simulate")
    public R<Void> simulate(@PathVariable Long id) {
        integrationService.simulateEventRule(id);
        return R.ok();
    }

    @SaCheckPermission("survey:integration:list")
    @GetMapping("/webhook")
    public R<SurveyWebhookConfigVo> getWebhook() {
        SurveyWebhookConfigDto dto = integrationService.getWebhook();
        return R.ok(dto == null ? null : VoConverter.toVo(dto, SurveyWebhookConfigVo.class));
    }

    @SaCheckPermission("survey:integration:edit")
    @PutMapping("/webhook")
    public R<Long> saveWebhook(@RequestBody SurveyWebhookConfigVo reqVo) {
        return R.ok(integrationService.saveWebhook(VoConverter.toDto(reqVo, SurveyWebhookConfigDto.class)));
    }

    @SaCheckPermission("survey:integration:test")
    @PostMapping("/webhook/test")
    public R<Void> testWebhook() {
        integrationService.testWebhook();
        return R.ok();
    }

    @SaCheckPermission("survey:integration:list")
    @GetMapping("/ai")
    public R<Map<String, Object>> getAi() {
        Map<String, Object> cfg = new LinkedHashMap<>();
        cfg.put("enabled", false);
        cfg.put("baseUrl", "");
        cfg.put("model", "");
        cfg.put("note", "AI 能力为私有化部署对接占位，未配置时文本分析使用关键词规则引擎");
        return R.ok(cfg);
    }

    @SaCheckPermission("survey:integration:edit")
    @PutMapping("/ai")
    public R<Void> saveAi(@RequestBody Map<String, Object> body) {
        return R.ok();
    }

    @SaCheckPermission("survey:integration:test")
    @PostMapping("/ai/test")
    public R<Map<String, Object>> testAi() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("reachable", false);
        result.put("message", "未配置私有化大模型地址，当前使用内置规则引擎（关键词分析）");
        return R.ok(result);
    }
}
