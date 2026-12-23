package org.dromara.survey.survey.controller.web;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.idempotent.annotation.RepeatSubmit;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.survey.survey.domain.vo.SurveyCreateResultVo;
import org.dromara.survey.survey.domain.vo.SurveyDetailVo;
import org.dromara.survey.survey.domain.vo.SurveyPageReqVo;
import org.dromara.survey.survey.domain.vo.SurveySaveVo;
import org.dromara.survey.survey.domain.vo.SurveyVersionVo;
import org.dromara.survey.survey.domain.vo.SurveyVo;
import org.dromara.survey.engine.question.QuestionMeta;
import org.dromara.survey.engine.question.QuestionValidator;
import org.dromara.survey.survey.converter.SurveyConverter;
import org.dromara.survey.survey.service.ISurveyService;
import org.dromara.survey.survey.domain.dto.SurveyCreateResultDto;
import org.dromara.survey.survey.domain.dto.SurveyDetailDto;
import org.dromara.survey.survey.domain.dto.SurveyDto;
import org.dromara.survey.survey.domain.dto.SurveyQueryDto;
import org.dromara.survey.survey.domain.dto.SurveyVersionDto;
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
 * 问卷管理
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/web/survey")
public class SurveyController extends BaseController {

    private final ISurveyService surveyService;
    private final QuestionValidator questionValidator;

    /**
     * 问卷分页
     *
     * @param reqVo     查询条件（VO）
     * @param pageQuery 分页参数
     */
    @SaCheckPermission("survey:manage:list")
    @GetMapping("/page")
    public TableDataInfo<SurveyVo> page(@Validated SurveyPageReqVo reqVo, PageQuery pageQuery) {
        SurveyQueryDto query = SurveyConverter.toQueryDto(reqVo);
        Page<SurveyDto> page = surveyService.page(query, pageQuery);
        return TableDataInfo.build(page.convert(SurveyConverter::toVo));
    }

    /**
     * 问卷详情（含查看版本与题目、逻辑规则）
     *
     * @param id        问卷ID
     * @param versionId 查看版本ID（可选；缺省取生效版本，否则取最新版本）
     */
    @SaCheckPermission("survey:manage:list")
    @GetMapping("/{id}")
    public R<SurveyDetailVo> detail(@NotNull(message = "问卷ID不能为空") @PathVariable Long id,
                                    @RequestParam(required = false) Long versionId) {
        SurveyDetailDto detail = surveyService.detail(id, versionId);
        return R.ok(SurveyConverter.toDetailVo(detail));
    }

    /**
     * 版本列表
     *
     * @param id 问卷ID
     */
    @SaCheckPermission("survey:manage:list")
    @GetMapping("/{id}/versions")
    public R<List<SurveyVersionVo>> versions(@NotNull(message = "问卷ID不能为空") @PathVariable Long id) {
        List<SurveyVersionDto> versions = surveyService.listVersions(id);
        return R.ok(SurveyConverter.toVersionVoList(versions));
    }

    /**
     * 新建问卷（自动创建 V1 草稿版本）
     *
     * @param reqVo 问卷信息与 V1 默认设置
     */
    @SaCheckPermission("survey:manage:add")
    @Log(title = "问卷管理", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<SurveyCreateResultVo> add(@Validated @RequestBody SurveySaveVo reqVo) {
        SurveyCreateResultDto result = surveyService.create(SurveyConverter.toSaveDto(reqVo));
        return R.ok(SurveyConverter.toCreateResultVo(result));
    }

    /**
     * 修改问卷基本信息/审批流
     *
     * @param reqVo 问卷信息（id 必填）
     */
    @SaCheckPermission("survey:manage:edit")
    @Log(title = "问卷管理", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping
    public R<Void> edit(@Validated @RequestBody SurveySaveVo reqVo) {
        surveyService.update(SurveyConverter.toSaveDto(reqVo));
        return R.ok();
    }

    /**
     * 软删问卷（进入回收站）
     *
     * @param ids 问卷ID集合
     */
    @SaCheckPermission("survey:manage:remove")
    @Log(title = "问卷管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public R<Void> remove(@PathVariable("ids") List<Long> ids) {
        surveyService.delete(ids);
        return R.ok();
    }

    /**
     * 基于任意历史版本创建新草稿版本
     *
     * @param id              问卷ID
     * @param sourceVersionId 源版本ID（缺省取最新版本）
     */
    @SaCheckPermission("survey:manage:version")
    @Log(title = "问卷版本", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping("/{id}/versions")
    public R<SurveyCreateResultVo> createVersion(@NotNull(message = "问卷ID不能为空") @PathVariable Long id,
                                                 @RequestParam(required = false) Long sourceVersionId) {
        SurveyCreateResultDto result = surveyService.createVersion(id, sourceVersionId);
        return R.ok(SurveyConverter.toCreateResultVo(result));
    }

    /**
     * 题型元数据（11 类基线题型 + 已注册扩展类）
     */
    @SaCheckPermission("survey:manage:list")
    @GetMapping("/question-types")
    public R<List<QuestionMeta>> questionTypes() {
        return R.ok(questionValidator.metas());
    }

    /**
     * 回收站分页
     */
    @SaCheckPermission("survey:recycle:list")
    @GetMapping("/recycle/page")
    public TableDataInfo<SurveyVo> recyclePage(@Validated SurveyPageReqVo reqVo, PageQuery pageQuery) {
        Page<SurveyDto> page = surveyService.recyclePage(SurveyConverter.toQueryDto(reqVo), pageQuery);
        return TableDataInfo.build(page.convert(SurveyConverter::toVo));
    }

    /**
     * 恢复问卷
     */
    @SaCheckPermission("survey:recycle:restore")
    @Log(title = "问卷回收站", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/recycle/{id}/restore")
    public R<Void> restore(@NotNull(message = "问卷ID不能为空") @PathVariable Long id) {
        surveyService.restore(List.of(id));
        return R.ok();
    }

    /**
     * 彻底删除（需传问卷名称确认）
     */
    @SaCheckPermission("survey:recycle:remove")
    @Log(title = "问卷回收站", businessType = BusinessType.DELETE)
    @DeleteMapping("/recycle/{ids}")
    public R<Void> purge(@PathVariable("ids") List<Long> ids,
                         @RequestParam String confirmTitle) {
        surveyService.purge(ids, confirmTitle);
        return R.ok();
    }
}
