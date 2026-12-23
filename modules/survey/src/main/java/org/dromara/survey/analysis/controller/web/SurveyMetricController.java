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
import org.dromara.survey.analysis.domain.vo.SurveyMetricVo;
import org.dromara.survey.analysis.service.ISurveyMetricService;
import org.dromara.survey.analysis.domain.dto.SurveyMetricDto;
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
 * 指标口径管理
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/web/metric")
public class SurveyMetricController extends BaseController {

    private final ISurveyMetricService metricService;

    /**
     * 分页查询指标口径
     */
    @SaCheckPermission("survey:metric:list")
    @GetMapping("/page")
    public TableDataInfo<SurveyMetricVo> page(SurveyMetricVo reqVo, PageQuery pageQuery) {
        Page<SurveyMetricDto> page = metricService.page(VoConverter.toDto(reqVo, SurveyMetricDto.class), pageQuery);
        return TableDataInfo.build(page.convert(dto -> VoConverter.toVo(dto, SurveyMetricVo.class)));
    }

    /**
     * 查询指标口径详情
     */
    @SaCheckPermission("survey:metric:list")
    @GetMapping("/{id}")
    public R<SurveyMetricVo> getInfo(@PathVariable Long id) {
        return R.ok(VoConverter.toVo(metricService.get(id), SurveyMetricVo.class));
    }

    /**
     * 新增指标口径
     */
    @SaCheckPermission("survey:metric:add")
    @Log(title = "指标口径", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<Long> add(@Validated @RequestBody SurveyMetricVo reqVo) {
        return R.ok(metricService.save(VoConverter.toDto(reqVo, SurveyMetricDto.class)));
    }

    /**
     * 修改指标口径
     */
    @SaCheckPermission("survey:metric:edit")
    @Log(title = "指标口径", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping
    public R<Void> edit(@Validated @RequestBody SurveyMetricVo reqVo) {
        metricService.update(VoConverter.toDto(reqVo, SurveyMetricDto.class));
        return R.ok();
    }

    /**
     * 删除指标口径
     */
    @SaCheckPermission("survey:metric:remove")
    @Log(title = "指标口径", businessType = BusinessType.DELETE)
    @RepeatSubmit()
    @DeleteMapping("/{ids}")
    public R<Void> remove(@PathVariable List<Long> ids) {
        metricService.remove(ids);
        return R.ok();
    }

    /**
     * 按口径重算指标当前值
     */
    @SaCheckPermission("survey:metric:edit")
    @Log(title = "指标口径管理", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/recalc")
    public R<Map<String, Object>> recalc(@PathVariable Long id) {
        return R.ok(metricService.recalc(id));
    }
}
