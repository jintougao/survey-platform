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
import org.dromara.survey.support.crud.VoConverter;
import org.dromara.survey.integration.controller.web.vo.SurveyWebhookLogVo;
import org.dromara.survey.integration.service.ISurveyWebhookLogService;
import org.dromara.survey.integration.service.dto.SurveyWebhookLogDto;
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
 * Webhook 推送日志
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/web/integration/webhook/log")
public class SurveyWebhookLogController extends BaseController {

    private final ISurveyWebhookLogService surveyWebhookLogService;

    /**
     * 分页
     */
    @SaCheckPermission("survey:integration:list")
    @GetMapping("/page")
    public TableDataInfo<SurveyWebhookLogVo> page(SurveyWebhookLogVo reqVo, PageQuery pageQuery) {
        Page<SurveyWebhookLogDto> page = surveyWebhookLogService.page(VoConverter.toDto(reqVo, SurveyWebhookLogDto.class), pageQuery);
        return TableDataInfo.build(page.convert(dto -> VoConverter.toVo(dto, SurveyWebhookLogVo.class)));
    }

    /**
     * 详情
     */
    @SaCheckPermission("survey:integration:list")
    @GetMapping("/{id}")
    public R<SurveyWebhookLogVo> getInfo(@PathVariable Long id) {
        return R.ok(VoConverter.toVo(surveyWebhookLogService.get(id), SurveyWebhookLogVo.class));
    }
}
