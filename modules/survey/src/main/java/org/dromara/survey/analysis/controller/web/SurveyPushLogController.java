package org.dromara.survey.analysis.controller.web;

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
import org.dromara.survey.analysis.controller.web.vo.SurveyPushLogVo;
import org.dromara.survey.analysis.service.ISurveyPushLogService;
import org.dromara.survey.analysis.service.dto.SurveyPushLogDto;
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
 * BI 推送日志
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/web/bi/push-log")
public class SurveyPushLogController extends BaseController {

    private final ISurveyPushLogService surveyPushLogService;

    /**
     * 分页
     */
    @SaCheckPermission("survey:bi:list")
    @GetMapping("/page")
    public TableDataInfo<SurveyPushLogVo> page(SurveyPushLogVo reqVo, PageQuery pageQuery) {
        Page<SurveyPushLogDto> page = surveyPushLogService.page(VoConverter.toDto(reqVo, SurveyPushLogDto.class), pageQuery);
        return TableDataInfo.build(page.convert(dto -> VoConverter.toVo(dto, SurveyPushLogVo.class)));
    }

    /**
     * 详情
     */
    @SaCheckPermission("survey:bi:list")
    @GetMapping("/{id}")
    public R<SurveyPushLogVo> getInfo(@PathVariable Long id) {
        return R.ok(VoConverter.toVo(surveyPushLogService.get(id), SurveyPushLogVo.class));
    }
}
