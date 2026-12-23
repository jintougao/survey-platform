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
import org.dromara.survey.analysis.domain.vo.SurveyReportVo;
import org.dromara.survey.analysis.service.ISurveyReportService;
import org.dromara.survey.analysis.domain.dto.SurveyReportDto;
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
 * AI 智能报告
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/web/report")
public class SurveyReportController extends BaseController {

    private final ISurveyReportService reportService;

    /**
     * 分页查询智能报告
     */
    @SaCheckPermission("survey:report:list")
    @GetMapping("/page")
    public TableDataInfo<SurveyReportVo> page(SurveyReportVo reqVo, PageQuery pageQuery) {
        Page<SurveyReportDto> page = reportService.page(VoConverter.toDto(reqVo, SurveyReportDto.class), pageQuery);
        return TableDataInfo.build(page.convert(dto -> VoConverter.toVo(dto, SurveyReportVo.class)));
    }

    /**
     * 查询智能报告详情
     */
    @SaCheckPermission("survey:report:list")
    @GetMapping("/{id}")
    public R<SurveyReportVo> detail(@PathVariable Long id) {
        return R.ok(VoConverter.toVo(reportService.get(id), SurveyReportVo.class));
    }

    /**
     * 生成智能报告
     */
    @SaCheckPermission("survey:report:generate")
    @Log(title = "智能报告", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping("/generate")
    public R<Long> generate(@Validated @RequestBody SurveyReportVo reqVo) {
        return R.ok(reportService.generate(VoConverter.toDto(reqVo, SurveyReportDto.class)));
    }

    /**
     * 手工更新报告内容
     */
    @SaCheckPermission("survey:report:edit")
    @Log(title = "智能报告", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/{id}/content")
    public R<Void> updateContent(@PathVariable Long id, @RequestBody Map<String, String> body) {
        reportService.updateContent(id, body == null ? null : body.get("content"));
        return R.ok();
    }

    /**
     * 导出报告（返回打印就绪 HTML）
     */
    @SaCheckPermission("survey:report:export")
    @GetMapping("/{id}/export-pdf")
    public R<Map<String, Object>> export(@PathVariable Long id) {
        return R.ok(reportService.export(id));
    }

    /**
     * 删除智能报告
     */
    @SaCheckPermission("survey:report:remove")
    @Log(title = "智能报告", businessType = BusinessType.DELETE)
    @RepeatSubmit()
    @DeleteMapping("/{ids}")
    public R<Void> remove(@PathVariable List<Long> ids) {
        reportService.remove(ids);
        return R.ok();
    }
}
