package org.dromara.survey.operation.controller.web;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.survey.operation.domain.vo.PraiseExtractVo;
import org.dromara.survey.operation.domain.vo.SurveyPraiseVo;
import org.dromara.survey.operation.service.ISurveyPraiseService;
import org.dromara.survey.operation.domain.dto.PraiseExtractDto;
import org.dromara.survey.operation.domain.dto.SurveyPraiseDto;
import org.dromara.survey.support.crud.VoConverter;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import org.dromara.common.idempotent.annotation.RepeatSubmit;
import java.util.List;
import java.util.Map;

/**
 * 表扬管理
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/web/praise")
public class SurveyPraiseController extends BaseController {

    private final ISurveyPraiseService praiseService;

    /**
     * 分页查询表扬记录
     */
    @SaCheckPermission("survey:praise:list")
    @GetMapping("/page")
    public TableDataInfo<SurveyPraiseVo> page(SurveyPraiseVo reqVo, PageQuery pageQuery) {
        Page<SurveyPraiseDto> page = praiseService.page(VoConverter.toDto(reqVo, SurveyPraiseDto.class), pageQuery);
        return TableDataInfo.build(page.convert(dto -> VoConverter.toVo(dto, SurveyPraiseVo.class)));
    }

    /**
     * 查询表扬记录详情
     */
    @SaCheckPermission("survey:praise:list")
    @GetMapping("/{id}")
    public R<SurveyPraiseVo> detail(@PathVariable Long id) {
        SurveyPraiseDto dto = praiseService.get(id);
        return R.ok(dto == null ? null : VoConverter.toVo(dto, SurveyPraiseVo.class));
    }

    /**
     * 查询表扬统计
     */
    @SaCheckPermission("survey:praise:stats")
    @GetMapping("/stats")
    public R<Object> stats() {
        return R.ok(praiseService.stats());
    }

    /**
     * 新增表扬记录
     */
    @SaCheckPermission("survey:praise:add")
    @Log(title = "表扬记录", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<Long> add(@Validated @RequestBody SurveyPraiseVo reqVo) {
        return R.ok(praiseService.save(VoConverter.toDto(reqVo, SurveyPraiseDto.class)));
    }

    /**
     * 修改表扬记录
     */
    @SaCheckPermission("survey:praise:edit")
    @Log(title = "表扬记录", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping
    public R<Void> edit(@Validated @RequestBody SurveyPraiseVo reqVo) {
        praiseService.update(VoConverter.toDto(reqVo, SurveyPraiseDto.class));
        return R.ok();
    }

    /**
     * 删除表扬记录
     */
    @SaCheckPermission("survey:praise:remove")
    @Log(title = "表扬记录", businessType = BusinessType.DELETE)
    @RepeatSubmit()
    @DeleteMapping("/{ids}")
    public R<Void> remove(@PathVariable List<Long> ids) {
        praiseService.remove(ids);
        return R.ok();
    }

    /**
     * AI 识别表扬内容并预填字段
     */
    @SaCheckPermission("survey:praise:add")
    @Log(title = "表扬管理", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/ai-extract")
    public R<PraiseExtractVo> aiExtract(@RequestBody Map<String, String> body) {
        PraiseExtractDto dto = praiseService.aiExtract(body == null ? null : body.get("content"));
        return R.ok(VoConverter.toVo(dto, PraiseExtractVo.class));
    }
}
