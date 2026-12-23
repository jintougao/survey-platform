package org.dromara.survey.collect.controller.web;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.survey.collect.domain.vo.DeliveryLogQueryVo;
import org.dromara.survey.collect.domain.vo.DeliverySendVo;
import org.dromara.survey.collect.domain.vo.DeliveryTriggerVo;
import org.dromara.survey.collect.domain.vo.LinkCreateVo;
import org.dromara.survey.collect.domain.vo.LinkResultVo;
import org.dromara.survey.collect.domain.vo.SurveyDeliveryLogVo;
import org.dromara.survey.collect.domain.vo.SurveyDeliveryVo;
import org.dromara.survey.collect.service.ISurveyDeliveryService;
import org.dromara.survey.collect.domain.dto.DeliveryLogQueryDto;
import org.dromara.survey.collect.domain.dto.DeliveryTriggerDto;
import org.dromara.survey.collect.domain.dto.LinkCreateDto;
import org.dromara.survey.collect.domain.dto.LinkResultDto;
import org.dromara.survey.collect.domain.dto.SurveyDeliveryDto;
import org.dromara.survey.collect.domain.dto.SurveyDeliveryLogDto;
import org.dromara.survey.support.crud.VoConverter;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import org.dromara.common.idempotent.annotation.RepeatSubmit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 投放任务管理
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/web/survey/delivery")
public class SurveyDeliveryController extends BaseController {

    private final ISurveyDeliveryService deliveryService;

    /**
     * 投放任务分页
     */
    @SaCheckPermission("survey:delivery:list")
    @GetMapping("/page")
    public TableDataInfo<SurveyDeliveryVo> page(SurveyDeliveryVo reqVo, PageQuery pageQuery) {
        Page<SurveyDeliveryDto> page = deliveryService.page(VoConverter.toDto(reqVo, SurveyDeliveryDto.class), pageQuery);
        return TableDataInfo.build(page.convert(dto -> VoConverter.toVo(dto, SurveyDeliveryVo.class)));
    }

    /**
     * 触达日志分页
     */
    @SaCheckPermission("survey:delivery:list")
    @GetMapping("/log/page")
    public TableDataInfo<SurveyDeliveryLogVo> logPage(@Validated DeliveryLogQueryVo query, PageQuery pageQuery) {
        Page<SurveyDeliveryLogDto> page = deliveryService.logPage(
            VoConverter.toDto(query, DeliveryLogQueryDto.class), pageQuery);
        return TableDataInfo.build(page.convert(dto -> VoConverter.toVo(dto, SurveyDeliveryLogVo.class)));
    }

    /**
     * 投放任务详情
     */
    @SaCheckPermission("survey:delivery:list")
    @GetMapping("/{id}")
    public R<SurveyDeliveryVo> detail(@PathVariable Long id) {
        return R.ok(VoConverter.toVo(deliveryService.detail(id), SurveyDeliveryVo.class));
    }

    /**
     * 创建投放任务
     */
    @SaCheckPermission("survey:delivery:add")
    @Log(title = "投放任务", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<Long> add(@Validated @RequestBody SurveyDeliveryVo reqVo) {
        return R.ok(deliveryService.create(VoConverter.toDto(reqVo, SurveyDeliveryDto.class)));
    }

    /**
     * 修改投放任务
     */
    @SaCheckPermission("survey:delivery:edit")
    @Log(title = "投放任务", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping
    public R<Void> edit(@Validated @RequestBody SurveyDeliveryVo reqVo) {
        deliveryService.update(VoConverter.toDto(reqVo, SurveyDeliveryDto.class));
        return R.ok();
    }

    /**
     * 取消草稿任务
     */
    @SaCheckPermission("survey:delivery:remove")
    @Log(title = "投放任务", businessType = BusinessType.DELETE)
    @RepeatSubmit()
    @DeleteMapping("/{ids}")
    public R<Void> remove(@PathVariable List<Long> ids) {
        deliveryService.remove(ids);
        return R.ok();
    }

    /**
     * 立即投放
     */
    @SaCheckPermission("survey:delivery:start")
    @Log(title = "投放任务", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/start")
    public R<Void> start(@PathVariable Long id) {
        deliveryService.start(id);
        return R.ok();
    }

    /**
     * 停止投放
     */
    @SaCheckPermission("survey:delivery:stop")
    @Log(title = "投放任务", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/stop")
    public R<Void> stop(@PathVariable Long id) {
        deliveryService.stop(id);
        return R.ok();
    }

    /**
     * 恢复投放
     */
    @SaCheckPermission("survey:delivery:edit")
    @Log(title = "投放任务", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/resume")
    public R<Void> resume(@PathVariable Long id) {
        deliveryService.resume(id);
        return R.ok();
    }

    /**
     * 手动下发
     */
    @SaCheckPermission("survey:delivery:trigger")
    @Log(title = "投放任务", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/trigger")
    public R<Void> trigger(@PathVariable Long id, @Validated @RequestBody DeliveryTriggerVo reqVo) {
        deliveryService.trigger(id, VoConverter.toDto(reqVo, DeliveryTriggerDto.class));
        return R.ok();
    }

    /**
     * 生成/刷新链接与二维码源
     */
    @SaCheckPermission("survey:delivery:link")
    @Log(title = "投放任务管理", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/link")
    public R<LinkResultVo> link(@PathVariable Long id, @Validated @RequestBody(required = false) LinkCreateVo reqVo) {
        LinkResultDto result = deliveryService.createLink(id, VoConverter.toDto(reqVo, LinkCreateDto.class));
        return R.ok(VoConverter.toVo(result, LinkResultVo.class));
    }

    /**
     * 下载二维码 PNG
     */
    @SaCheckPermission("survey:delivery:link")
    @GetMapping("/{id}/qrcode")
    public ResponseEntity<byte[]> qrcode(@PathVariable Long id) {
        byte[] png = deliveryService.qrcode(id);
        return ResponseEntity.ok()
            .contentType(MediaType.IMAGE_PNG)
            .cacheControl(CacheControl.noCache())
            .body(png);
    }

    /**
     * 获取嵌入代码
     */
    @SaCheckPermission("survey:delivery:link")
    @GetMapping("/{id}/embed-code")
    public R<Map<String, String>> embedCode(@PathVariable Long id,
                                            @RequestParam(defaultValue = "iframe") String form,
                                            @RequestParam(required = false) Integer height) {
        Map<String, String> result = new LinkedHashMap<>();
        result.put("code", deliveryService.embedCode(id, form, height));
        return R.ok(result);
    }

    /**
     * 解析短信名单（按行解析 手机号,姓名）
     */
    @SaCheckPermission("survey:delivery:sms")
    @PostMapping("/{id}/sms/parse")
    public R<Map<String, Object>> smsParse(@PathVariable Long id, @Validated @RequestBody DeliverySendVo reqVo) {
        List<Map<String, String>> parsed = new ArrayList<>();
        if (reqVo != null && reqVo.getContent() != null) {
            for (String line : reqVo.getContent().split("\\r?\\n")) {
                String trimmed = line.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                String[] parts = trimmed.split("[,，\\t ]+");
                String phone = parts[0];
                if (!phone.matches("\\d{6,20}")) {
                    continue;
                }
                Map<String, String> row = new LinkedHashMap<>();
                row.put("phone", phone.length() >= 7 ? phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4) : phone);
                row.put("name", parts.length > 1 ? parts[1] : "");
                parsed.add(row);
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("count", parsed.size());
        result.put("preview", parsed.size() > 50 ? parsed.subList(0, 50) : parsed);
        return R.ok(result);
    }

    /**
     * 批量发送短信（异步，返回批次号；短信网关为外部适配占位）
     */
    @SaCheckPermission("survey:delivery:sms")
    @Log(title = "投放任务", businessType = BusinessType.OTHER)
    @RepeatSubmit()
    @PostMapping("/{id}/sms/send")
    public R<String> smsSend(@PathVariable Long id, @Validated @RequestBody DeliverySendVo reqVo) {
        int count = countTargets(reqVo);
        String batchNo = deliveryService.sendBatch(id, "SMS",
            reqVo != null && reqVo.getChannelCode() != null ? reqVo.getChannelCode() : "SMS", count,
            reqVo == null ? null : reqVo.getContent());
        return R.ok(batchNo);
    }

    /**
     * 短信投送日志
     */
    @SaCheckPermission("survey:delivery:list")
    @GetMapping("/{id}/sms/log/page")
    public TableDataInfo<SurveyDeliveryLogVo> smsLog(@PathVariable Long id, PageQuery pageQuery) {
        DeliveryLogQueryDto query = new DeliveryLogQueryDto();
        query.setDeliveryId(id);
        query.setChannelCode("SMS");
        Page<SurveyDeliveryLogDto> page = deliveryService.logPage(query, pageQuery);
        return TableDataInfo.build(page.convert(dto -> VoConverter.toVo(dto, SurveyDeliveryLogVo.class)));
    }

    /**
     * 批量下发待办
     */
    @SaCheckPermission("survey:delivery:todo")
    @Log(title = "投放任务", businessType = BusinessType.OTHER)
    @RepeatSubmit()
    @PostMapping("/{id}/todo/send")
    public R<String> todoSend(@PathVariable Long id, @Validated @RequestBody DeliverySendVo reqVo) {
        int count = countTargets(reqVo);
        String batchNo = deliveryService.sendBatch(id, "TODO",
            reqVo != null && reqVo.getChannelCode() != null ? reqVo.getChannelCode() : "OA_TODO", count,
            reqVo == null ? null : reqVo.getContent());
        return R.ok(batchNo);
    }

    /**
     * 待办下发日志
     */
    @SaCheckPermission("survey:delivery:list")
    @GetMapping("/{id}/todo/log/page")
    public TableDataInfo<SurveyDeliveryLogVo> todoLog(@PathVariable Long id, PageQuery pageQuery) {
        DeliveryLogQueryDto query = new DeliveryLogQueryDto();
        query.setDeliveryId(id);
        query.setAction("TODO");
        Page<SurveyDeliveryLogDto> page = deliveryService.logPage(query, pageQuery);
        return TableDataInfo.build(page.convert(dto -> VoConverter.toVo(dto, SurveyDeliveryLogVo.class)));
    }

    /**
     * 统计下发目标人数（手机号数 + 用户ID数）
     */
    private int countTargets(DeliverySendVo reqVo) {
        if (reqVo == null) {
            return 0;
        }
        return (reqVo.getPhones() == null ? 0 : reqVo.getPhones().size())
            + (reqVo.getUserIds() == null ? 0 : reqVo.getUserIds().size());
    }
}
