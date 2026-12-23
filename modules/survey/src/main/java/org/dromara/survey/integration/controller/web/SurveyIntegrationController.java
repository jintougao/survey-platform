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
import org.dromara.survey.integration.domain.vo.SurveyEventRuleVo;
import org.dromara.survey.integration.domain.vo.SurveyOpenAppVo;
import org.dromara.survey.integration.domain.vo.SurveyWebhookConfigVo;
import org.dromara.survey.integration.service.IIntegrationService;
import org.dromara.survey.integration.domain.dto.SurveyEventRuleDto;
import org.dromara.survey.integration.domain.dto.SurveyOpenAppDto;
import org.dromara.survey.integration.domain.dto.SurveyWebhookConfigDto;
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

import org.dromara.common.idempotent.annotation.RepeatSubmit;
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

    /**
     * 查询集成概览统计
     */
    @SaCheckPermission("survey:integration:list")
    @GetMapping("/overview")
    public R<Map<String, Object>> overview() {
        return R.ok(integrationService.overview());
    }

    /**
     * 分页查询开放平台应用
     */
    @SaCheckPermission("survey:integration:list")
    @GetMapping("/open-app/page")
    public TableDataInfo<SurveyOpenAppVo> appPage(SurveyOpenAppVo reqVo, PageQuery pageQuery) {
        Page<SurveyOpenAppDto> page = integrationService.appPage(VoConverter.toDto(reqVo, SurveyOpenAppDto.class), pageQuery);
        return TableDataInfo.build(page.convert(dto -> VoConverter.toVo(dto, SurveyOpenAppVo.class)));
    }

    /**
     * 新建开放平台应用
     */
    @SaCheckPermission("survey:integration:list")
    @Log(title = "开放平台应用", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping("/open-app")
    public R<Long> addApp(@Validated @RequestBody SurveyOpenAppVo reqVo) {
        return R.ok(integrationService.saveApp(VoConverter.toDto(reqVo, SurveyOpenAppDto.class)));
    }

    /**
     * 修改开放平台应用
     */
    @SaCheckPermission("survey:integration:edit")
    @Log(title = "开放平台应用", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/open-app")
    public R<Void> editApp(@Validated @RequestBody SurveyOpenAppVo reqVo) {
        integrationService.updateApp(VoConverter.toDto(reqVo, SurveyOpenAppDto.class));
        return R.ok();
    }

    /**
     * 删除开放平台应用
     */
    @SaCheckPermission("survey:integration:edit")
    @Log(title = "开放平台应用", businessType = BusinessType.DELETE)
    @RepeatSubmit()
    @DeleteMapping("/open-app/{ids}")
    public R<Void> removeApps(@PathVariable List<Long> ids) {
        integrationService.removeApps(ids);
        return R.ok();
    }

    /**
     * 轮换应用密钥
     */
    @SaCheckPermission("survey:integration:edit")
    @Log(title = "集成与开放管理", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/open-app/{id}/rotate-secret")
    public R<String> rotateSecret(@PathVariable Long id) {
        return R.ok(integrationService.rotateSecret(id));
    }

    /**
     * 分页查询事件规则
     */
    @SaCheckPermission("survey:integration:list")
    @GetMapping("/event-rule/page")
    public TableDataInfo<SurveyEventRuleVo> eventRulePage(SurveyEventRuleVo reqVo, PageQuery pageQuery) {
        Page<SurveyEventRuleDto> page = integrationService.eventRulePage(VoConverter.toDto(reqVo, SurveyEventRuleDto.class), pageQuery);
        return TableDataInfo.build(page.convert(dto -> VoConverter.toVo(dto, SurveyEventRuleVo.class)));
    }

    /**
     * 新建事件规则
     */
    @SaCheckPermission("survey:integration:edit")
    @Log(title = "集成与开放管理", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping("/event-rule")
    public R<Long> addEventRule(@Validated @RequestBody SurveyEventRuleVo reqVo) {
        return R.ok(integrationService.saveEventRule(VoConverter.toDto(reqVo, SurveyEventRuleDto.class)));
    }

    /**
     * 修改事件规则
     */
    @SaCheckPermission("survey:integration:edit")
    @Log(title = "集成与开放管理", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/event-rule")
    public R<Void> editEventRule(@Validated @RequestBody SurveyEventRuleVo reqVo) {
        integrationService.updateEventRule(VoConverter.toDto(reqVo, SurveyEventRuleDto.class));
        return R.ok();
    }

    /**
     * 删除事件规则
     */
    @SaCheckPermission("survey:integration:edit")
    @Log(title = "集成与开放管理", businessType = BusinessType.DELETE)
    @RepeatSubmit()
    @DeleteMapping("/event-rule/{ids}")
    public R<Void> removeEventRules(@PathVariable List<Long> ids) {
        integrationService.removeEventRules(ids);
        return R.ok();
    }

    /**
     * 模拟触发事件规则
     */
    @SaCheckPermission("survey:integration:test")
    @Log(title = "集成与开放管理", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/event-rule/{id}/simulate")
    public R<Void> simulate(@PathVariable Long id) {
        integrationService.simulateEventRule(id);
        return R.ok();
    }

    /**
     * 查询 Webhook 配置
     */
    @SaCheckPermission("survey:integration:list")
    @GetMapping("/webhook")
    public R<SurveyWebhookConfigVo> getWebhook() {
        SurveyWebhookConfigDto dto = integrationService.getWebhook();
        return R.ok(dto == null ? null : VoConverter.toVo(dto, SurveyWebhookConfigVo.class));
    }

    /**
     * 保存 Webhook 配置
     */
    @SaCheckPermission("survey:integration:edit")
    @Log(title = "集成与开放管理", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/webhook")
    public R<Long> saveWebhook(@Validated @RequestBody SurveyWebhookConfigVo reqVo) {
        return R.ok(integrationService.saveWebhook(VoConverter.toDto(reqVo, SurveyWebhookConfigDto.class)));
    }

    /**
     * 发送 Webhook 测试事件
     */
    @SaCheckPermission("survey:integration:test")
    @Log(title = "集成与开放管理", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/webhook/test")
    public R<Void> testWebhook() {
        integrationService.testWebhook();
        return R.ok();
    }

    /**
     * 查询 AI 能力配置（占位，当前未启用）
     */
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

    /**
     * 保存 AI 能力配置（占位，暂不生效）
     */
    @SaCheckPermission("survey:integration:edit")
    @Log(title = "集成与开放管理", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/ai")
    public R<Void> saveAi(@RequestBody Map<String, Object> body) {
        return R.ok();
    }

    /**
     * 测试 AI 能力连通性（占位）
     */
    @SaCheckPermission("survey:integration:test")
    @Log(title = "集成与开放管理", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/ai/test")
    public R<Map<String, Object>> testAi() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("reachable", false);
        result.put("message", "未配置私有化大模型地址，当前使用内置规则引擎（关键词分析）");
        return R.ok(result);
    }
}
