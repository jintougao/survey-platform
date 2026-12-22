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
import org.dromara.survey.integration.controller.web.vo.SurveyOpenCallLogVo;
import org.dromara.survey.integration.service.ISurveyOpenCallLogService;
import org.dromara.survey.integration.service.dto.SurveyOpenCallLogDto;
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
 * 开放平台调用日志
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/web/integration/open-call-log")
public class SurveyOpenCallLogController extends BaseController {

    private final ISurveyOpenCallLogService surveyOpenCallLogService;

    /**
     * 分页
     */
    @SaCheckPermission("survey:integration:list")
    @GetMapping("/page")
    public TableDataInfo<SurveyOpenCallLogVo> page(SurveyOpenCallLogVo reqVo, PageQuery pageQuery) {
        Page<SurveyOpenCallLogDto> page = surveyOpenCallLogService.page(VoConverter.toDto(reqVo, SurveyOpenCallLogDto.class), pageQuery);
        return TableDataInfo.build(page.convert(dto -> VoConverter.toVo(dto, SurveyOpenCallLogVo.class)));
    }

    /**
     * 详情
     */
    @SaCheckPermission("survey:integration:list")
    @GetMapping("/{id}")
    public R<SurveyOpenCallLogVo> getInfo(@PathVariable Long id) {
        return R.ok(VoConverter.toVo(surveyOpenCallLogService.get(id), SurveyOpenCallLogVo.class));
    }
}
