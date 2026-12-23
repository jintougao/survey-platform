package org.dromara.survey.survey.controller.web;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.idempotent.annotation.RepeatSubmit;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.web.core.BaseController;
import org.dromara.survey.survey.domain.vo.QuestionBatchSaveResultVo;
import org.dromara.survey.survey.domain.vo.QuestionBatchSaveVo;
import org.dromara.survey.survey.domain.vo.QuestionSaveResultVo;
import org.dromara.survey.survey.domain.vo.QuestionSaveVo;
import org.dromara.survey.survey.converter.SurveyConverter;
import org.dromara.survey.survey.service.ISurveyQuestionService;
import org.dromara.survey.survey.domain.dto.QuestionBatchSaveDto;
import org.dromara.survey.survey.domain.dto.QuestionBatchSaveResultDto;
import org.dromara.survey.survey.domain.dto.QuestionSaveDto;
import org.dromara.survey.survey.domain.dto.QuestionSaveResultDto;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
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
     * 问卷设计-配置问卷题目（id 为空新增；id 非空修改/排序）
     *
     * @param versionId 版本ID
     * @param reqVo     题目内容与卷内配置（修改时 id 为版本题目关系ID）
     */
    @SaCheckPermission("survey:manage:edit")
    @Log(title = "问卷设计-配置问卷题目", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @RequestMapping(method = {RequestMethod.POST, RequestMethod.PUT})
    public R<QuestionSaveResultVo> saveQuestion(@NotNull(message = "版本ID不能为空") @PathVariable Long versionId,
                                                @Validated @RequestBody QuestionSaveVo reqVo) {
        QuestionSaveDto dto = SurveyConverter.toQuestionSaveDto(reqVo);
        QuestionSaveResultDto result = surveyQuestionService.saveOrUpdate(versionId, dto);
        return R.ok(SurveyConverter.toQuestionSaveResultVo(result));
    }

    /**
     * 问卷设计-批量配置问卷题目（同一事务批量新增/修改题目 + 全量保存题目间逻辑关系）
     */
    @SaCheckPermission("survey:manage:edit")
    @Log(title = "问卷设计-配置问卷题目", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @RequestMapping(value = "/batch", method = {RequestMethod.POST, RequestMethod.PUT})
    public R<QuestionBatchSaveResultVo> batchSaveQuestions(@NotNull(message = "版本ID不能为空") @PathVariable Long versionId,
                                                           @RequestBody QuestionBatchSaveVo reqVo) {
        QuestionBatchSaveDto dto = SurveyConverter.toQuestionBatchSaveDto(reqVo);
        QuestionBatchSaveResultDto result = surveyQuestionService.batchSave(versionId, dto);
        return R.ok(SurveyConverter.toQuestionBatchSaveResultVo(result));
    }

    /**
     * 删除题目（软删关系行；题目库行无其它有效引用时物理删除）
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
