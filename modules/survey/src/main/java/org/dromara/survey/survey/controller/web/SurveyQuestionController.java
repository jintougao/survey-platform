package org.dromara.survey.survey.controller.web;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.idempotent.annotation.RepeatSubmit;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.web.core.BaseController;
import org.dromara.survey.survey.controller.web.vo.QuestionSaveResultVo;
import org.dromara.survey.survey.controller.web.vo.QuestionSaveVo;
import org.dromara.survey.survey.converter.SurveyConverter;
import org.dromara.survey.survey.service.ISurveyQuestionService;
import org.dromara.survey.survey.service.dto.QuestionSaveDto;
import org.dromara.survey.survey.service.dto.QuestionSaveResultDto;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 问卷版本题目维护（题目库内容 + 卷内关系行 + 写时复制）
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/web/survey/version/{versionId}/questions")
public class SurveyQuestionController extends BaseController {

    private final ISurveyQuestionService surveyQuestionService;

    /**
     * 新增题目（新建题目库行或引用已有启用题目，并插入关系行）
     *
     * @param versionId 版本ID
     * @param reqVo     题目内容与卷内配置
     */
    @SaCheckPermission("survey:manage:edit")
    @Log(title = "问卷题目", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<QuestionSaveResultVo> add(@NotNull(message = "版本ID不能为空") @PathVariable Long versionId,
                                       @Validated @RequestBody QuestionSaveVo reqVo) {
        QuestionSaveDto dto = SurveyConverter.toQuestionSaveDto(reqVo);
        QuestionSaveResultDto result = surveyQuestionService.add(versionId, dto);
        return R.ok(SurveyConverter.toQuestionSaveResultVo(result));
    }

    /**
     * 修改题目（卷内配置直接改关系行；题目内容按引用计数原地更新或写时复制）
     *
     * @param versionId 版本ID
     * @param reqVo     题目内容与卷内配置（id 为版本题目关系ID）
     */
    @SaCheckPermission("survey:manage:edit")
    @Log(title = "问卷题目", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping
    public R<QuestionSaveResultVo> update(@NotNull(message = "版本ID不能为空") @PathVariable Long versionId,
                                          @Validated @RequestBody QuestionSaveVo reqVo) {
        QuestionSaveDto dto = SurveyConverter.toQuestionSaveDto(reqVo);
        QuestionSaveResultDto result = surveyQuestionService.update(versionId, dto);
        return R.ok(SurveyConverter.toQuestionSaveResultVo(result));
    }

    /**
     * 删除题目（软删关系行，不删题目库行）
     *
     * @param versionId 版本ID
     * @param ids       版本题目ID（关系行ID）集合
     */
    @SaCheckPermission("survey:manage:edit")
    @Log(title = "问卷题目", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public R<Void> remove(@NotNull(message = "版本ID不能为空") @PathVariable Long versionId,
                          @PathVariable("ids") List<Long> ids) {
        surveyQuestionService.delete(versionId, ids);
        return R.ok();
    }
}
