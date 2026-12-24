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
import org.dromara.survey.engine.question.QuestionMeta;
import org.dromara.survey.engine.question.QuestionValidator;
import org.dromara.survey.survey.converter.SurveyConverter;
import org.dromara.survey.survey.domain.dto.LogicRuleDto;
import org.dromara.survey.survey.domain.dto.MissingTranslationDto;
import org.dromara.survey.survey.domain.dto.SurveyCreateResultDto;
import org.dromara.survey.survey.domain.dto.SurveyDeleteResultDto;
import org.dromara.survey.survey.domain.dto.SurveyDesignSaveDto;
import org.dromara.survey.survey.domain.dto.SurveyDto;
import org.dromara.survey.survey.domain.dto.SurveyQueryDto;
import org.dromara.survey.survey.domain.dto.SurveyVersionHistoryDto;
import org.dromara.survey.survey.domain.dto.SurveyVersionUpdateDto;
import org.dromara.survey.survey.domain.vo.LogicRuleListVo;
import org.dromara.survey.survey.domain.vo.MissingTranslationVo;
import org.dromara.survey.survey.domain.vo.SurveyCreateResultVo;
import org.dromara.survey.survey.domain.vo.SurveyDeleteResultVo;
import org.dromara.survey.survey.domain.vo.SurveyDesignSaveVo;
import org.dromara.survey.survey.domain.vo.SurveyPageReqVo;
import org.dromara.survey.survey.domain.vo.SurveyPreviewVo;
import org.dromara.survey.survey.domain.vo.SurveySaveVo;
import org.dromara.survey.survey.domain.vo.SurveyVersionHistoryVo;
import org.dromara.survey.survey.domain.vo.SurveyVersionUpdateVo;
import org.dromara.survey.survey.domain.vo.SurveyVo;
import org.dromara.survey.survey.service.ISurveyDesignService;
import org.dromara.survey.survey.service.ISurveyService;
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
    private final ISurveyDesignService surveyDesignService;
    private final QuestionValidator questionValidator;

    /**
     * 题型元数据（11 类基线题型 + 已注册扩展类）
     */
    @SaCheckPermission("survey:manage:list")
    @GetMapping("/question-types")
    public R<List<QuestionMeta>> questionTypes() {
        return R.ok(questionValidator.metas());
    }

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
     * 新建问卷基本信息
     */
    @SaCheckPermission("survey:manage:add")
    @Log(title = "问卷管理", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<SurveyCreateResultVo> add(@Validated @RequestBody SurveySaveVo reqVo) {
        SurveyCreateResultDto result = surveyDesignService.createSurvey(SurveyConverter.toSaveDto(reqVo));//自动创建 V1 草稿版本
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
     * 获取问卷(版本)详情（设计器加载 / 编辑回显：问卷基本信息 + 版本外观/设置 + 题目及顺序 + 逻辑规则 + 全部翻译）
     */
    @SaCheckPermission("survey:manage:list")
    @GetMapping("/version/{versionId}")
    public R<SurveyPreviewVo> detail(@NotNull(message = "版本ID不能为空") @PathVariable Long versionId) {
        return R.ok(SurveyConverter.toPreviewVo(surveyDesignService.detail(versionId)));
    }

    //版本只读预览（仅启用题目；其余同版本详情）
    /*@SaCheckPermission("survey:manage:list")
    @GetMapping("/version/{versionId}/preview")
    public R<SurveyPreviewVo> preview(@NotNull(message = "版本ID不能为空") @PathVariable Long versionId) {
        return R.ok(SurveyConverter.toPreviewVo(surveyDesignService.preview(versionId)));
    }*/

    /**
     * 问卷设计存为草稿 / 发布新版本 publish=true 时会自动提交审批：
     * 存在草稿版本时执行更新（仅允许更新草稿版本，传 sourceVersionId 时按源版本重置草稿内容）；
     * 无草稿版本时：存在待审批版本则阻断；存在已驳回版本则编辑该版本（重新提交沿用同版本号）；否则新建版本（缺省取最新版本为源）；
     * 入参同时维护版本外观/设置、题目与逻辑关系、全部翻译；
     *
     * @param id              问卷ID
     * @param sourceVersionId 源版本ID（更新草稿或已驳回版本时缺省不重置内容；新建时缺省取最新版本）
     * @param reqVo           设计保存入参（可空：仅打开/创建草稿版本）
     */
    @SaCheckPermission("survey:manage:version")
    @Log(title = "问卷版本", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping("/{id}/versions")
    public R<SurveyCreateResultVo> saveDesign(@NotNull(message = "问卷ID不能为空") @PathVariable Long id,
                                              @RequestParam(required = false) Long sourceVersionId,
                                              @Validated @RequestBody(required = false) SurveyDesignSaveVo reqVo) {
        SurveyDesignSaveDto dto = SurveyConverter.toDesignSaveDto(reqVo);
        SurveyCreateResultDto result = surveyDesignService.saveDesign(id, sourceVersionId, dto);
        SurveyCreateResultVo vo = SurveyConverter.toCreateResultVo(result);
        if (Boolean.FALSE.equals(result.getSuccess())) {
            return R.fail(result.getMessage(), vo);
        }
        return R.ok(vo);
    }

    /**
     * 查询版本逻辑规则（设计器回显）
     *
     * @param versionId 版本ID
     */
    @SaCheckPermission("survey:manage:list")
    @GetMapping("/version/{versionId}/logic-rules")
    public R<LogicRuleListVo> listLogicRules(@NotNull(message = "版本ID不能为空") @PathVariable Long versionId) {
        List<LogicRuleDto> rules = surveyDesignService.listLogicRules(versionId);
        LogicRuleListVo vo = new LogicRuleListVo();
        vo.setRules(SurveyConverter.toLogicRuleVoList(rules));
        return R.ok(vo);
    }

    /**
     * 预检题目译文完整性
     */
    @SaCheckPermission("survey:manage:list")
    @GetMapping("/version/{versionId}/texts/validate")
    public R<List<MissingTranslationVo>> validateTexts(@NotNull(message = "版本ID不能为空") @PathVariable Long versionId,
                                                       @RequestParam(required = false) List<Integer> langs) {
        List<MissingTranslationDto> missing = surveyDesignService.validateTexts(versionId, langs);
        return R.ok(SurveyConverter.toMissingVoList(missing));
    }

    /**
     * 软删问卷（进入回收站）；存在应答数据时返回失败结果与已回收数量
     *
     * @param ids 问卷ID集合
     */
    @SaCheckPermission("survey:manage:remove")
    @Log(title = "问卷管理", businessType = BusinessType.DELETE)
    @RepeatSubmit()
    @DeleteMapping("/{ids}")
    public R<SurveyDeleteResultVo> remove(@PathVariable("ids") List<Long> ids) {
        SurveyDeleteResultDto result = surveyService.delete(ids);
        SurveyDeleteResultVo vo = SurveyConverter.toDeleteResultVo(result);
        if (Boolean.TRUE.equals(result.getSuccess())) {
            return R.ok(vo);
        }
        return R.fail(result.getMessage(), vo);
    }

    /**
     * 历史版本列表（含版本设置、题目、逻辑规则、审批人与当前版本标识）
     *
     * @param id 问卷ID
     */
    @SaCheckPermission("survey:manage:list")
    @GetMapping("/{id}/versions")
    public R<List<SurveyVersionHistoryVo>> versions(@NotNull(message = "问卷ID不能为空") @PathVariable Long id) {
        List<SurveyVersionHistoryDto> versions = surveyDesignService.listVersions(id);
        return R.ok(SurveyConverter.toVersionHistoryVoList(versions));
    }

    /**
     * 修改版本设置（仅草稿/已驳回版本可编辑）
     *
     * @param versionId 版本ID
     * @param reqVo     版本设置
     */
    @SaCheckPermission("survey:manage:edit")
    @Log(title = "问卷版本", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/version/{versionId}")
    public R<Void> update(@NotNull(message = "版本ID不能为空") @PathVariable Long versionId,
                          @Validated @RequestBody SurveyVersionUpdateVo reqVo) {
        SurveyVersionUpdateDto dto = SurveyConverter.toVersionUpdateDto(reqVo);
        dto.setId(versionId);
        surveyDesignService.updateVersionSettings(dto);
        return R.ok();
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
     * 彻底删除（需传问卷名称确认-只能删除回收站的数据）
     */
    @SaCheckPermission("survey:recycle:remove")
    @Log(title = "问卷回收站", businessType = BusinessType.DELETE)
    @RepeatSubmit()
    @DeleteMapping("/recycle/{ids}")
    public R<Void> purge(@PathVariable("ids") List<Long> ids,
                         @RequestParam String confirmTitle) {
        surveyService.purge(ids, confirmTitle);
        return R.ok();
    }
}
