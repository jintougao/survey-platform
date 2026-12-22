package org.dromara.survey.collect.controller.app;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.utils.ServletUtils;
import org.dromara.common.web.core.BaseController;
import org.dromara.survey.collect.controller.app.vo.AnswerSubmitResultVo;
import org.dromara.survey.collect.controller.app.vo.AnswerSubmitVo;
import org.dromara.survey.collect.controller.app.vo.AnswerVo;
import org.dromara.survey.collect.controller.app.vo.AppSurveyDetailVo;
import org.dromara.survey.collect.controller.app.vo.DraftSaveVo;
import org.dromara.survey.collect.controller.app.vo.DraftVo;
import org.dromara.survey.collect.controller.app.vo.SurveyEntryVo;
import org.dromara.survey.collect.controller.app.vo.TextsVo;
import org.dromara.survey.collect.converter.AnswerConverter;
import org.dromara.survey.collect.controller.web.vo.AnswerDetailVo;
import org.dromara.survey.collect.service.IAnswerService;
import org.dromara.survey.collect.service.dto.AnswerDetailDto;
import org.dromara.survey.collect.service.dto.AnswerDraftDto;
import org.dromara.survey.collect.service.dto.AnswerSubmitResultDto;
import org.dromara.survey.collect.service.dto.AppSurveyDetailDto;
import org.dromara.survey.collect.service.dto.SurveyEntryDto;
import org.dromara.survey.survey.service.dto.SurveyTextDto;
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

import java.util.List;

/**
 * C 端作答（患者端 / 员工端共用）
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/app/survey")
public class AppSurveyController extends BaseController {

    private final IAnswerService answerService;

    /**
     * 入口解析 / 落地页
     */
    @GetMapping("/entry/{linkNo}")
    public R<SurveyEntryVo> entry(@PathVariable String linkNo) {
        SurveyEntryDto dto = answerService.entry(linkNo);
        return R.ok(AnswerConverter.toEntryVo(dto));
    }

    /**
     * 作答页详情（含多语言文案统一视图）
     */
    @GetMapping("/{surveyId}")
    public R<AppSurveyDetailVo> detail(@PathVariable Long surveyId, @RequestParam(required = false) Integer lang) {
        AppSurveyDetailDto dto = answerService.detail(surveyId, lang);
        return R.ok(AnswerConverter.toAppDetailVo(dto));
    }

    /**
     * 增量文本（切换语言时按需拉取）
     */
    @GetMapping("/{surveyId}/texts")
    public R<TextsVo> texts(@PathVariable Long surveyId, @RequestParam Integer lang) {
        List<SurveyTextDto> texts = answerService.texts(surveyId, lang);
        return R.ok(AnswerConverter.toTextsVo(lang, texts));
    }

    /**
     * 提交答卷
     */
    @PostMapping("/{surveyId}/submit")
    public R<AnswerSubmitResultVo> submit(@PathVariable Long surveyId, @Valid @RequestBody AnswerSubmitVo reqVo) {
        AnswerSubmitResultDto result = answerService.submit(surveyId, AnswerConverter.toSubmitDto(reqVo), ServletUtils.getClientIP());
        return R.ok(AnswerConverter.toSubmitResultVo(result));
    }

    /**
     * 保存/覆盖草稿
     */
    @PutMapping("/{surveyId}/draft")
    public R<Void> saveDraft(@PathVariable Long surveyId, @RequestBody DraftSaveVo reqVo) {
        answerService.saveDraft(surveyId, AnswerConverter.toAnswersJson(reqVo), ServletUtils.getClientIP());
        return R.ok();
    }

    /**
     * 读取草稿
     */
    @GetMapping("/{surveyId}/draft")
    public R<DraftVo> getDraft(@PathVariable Long surveyId) {
        AnswerDraftDto draft = answerService.getDraft(surveyId, ServletUtils.getClientIP());
        return R.ok(AnswerConverter.toDraftVo(draft));
    }

    /**
     * 清空草稿
     */
    @DeleteMapping("/{surveyId}/draft")
    public R<Void> deleteDraft(@PathVariable Long surveyId) {
        answerService.deleteDraft(surveyId, ServletUtils.getClientIP());
        return R.ok();
    }

    /**
     * 我的答卷列表
     */
    @GetMapping("/my")
    public R<List<AnswerVo>> myAnswers() {
        return R.ok(AnswerConverter.toAnswerVoList(answerService.myAnswers(ServletUtils.getClientIP())));
    }

    /**
     * 我的答卷详情
     */
    @GetMapping("/my/{answerId}")
    public R<AnswerDetailVo> myAnswerDetail(@NotNull @PathVariable Long answerId) {
        AnswerDetailDto detail = answerService.myAnswerDetail(answerId, ServletUtils.getClientIP());
        return R.ok(AnswerConverter.toDetailVo(detail));
    }
}
