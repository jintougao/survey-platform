package org.dromara.survey.analysis.controller.web;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.survey.analysis.domain.dto.SurveyStatDto;
import org.dromara.survey.analysis.domain.vo.SurveyStatVo;
import org.dromara.survey.analysis.service.ISurveyStatService;
import org.dromara.survey.support.crud.VoConverter;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 问卷统计
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/web/survey/stat")
public class SurveyStatController extends BaseController {

    private final ISurveyStatService statService;

    /**
     * 问卷统计（按题型 handler.stat）
     */
    @SaCheckPermission("survey:stat:view")
    @GetMapping("/{surveyId}")
    public R<SurveyStatVo> stat(@PathVariable Long surveyId, @RequestParam(required = false) Long versionId) {
        SurveyStatDto dto = statService.stat(surveyId, versionId);
        return R.ok(VoConverter.toVo(dto, SurveyStatVo.class));
    }
}
