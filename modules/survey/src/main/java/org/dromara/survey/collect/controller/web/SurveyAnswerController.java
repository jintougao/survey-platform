package org.dromara.survey.collect.controller.web;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.excel.utils.ExcelUtil;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.survey.collect.controller.app.vo.AnswerVo;
import org.dromara.survey.collect.controller.web.vo.AnswerDetailVo;
import org.dromara.survey.collect.controller.web.vo.AnswerExportVo;
import org.dromara.survey.collect.controller.web.vo.AnswerMetricsVo;
import org.dromara.survey.collect.controller.web.vo.AnswerPageReqVo;
import org.dromara.survey.collect.controller.web.vo.PoolStatsVo;
import org.dromara.survey.collect.converter.AnswerConverter;
import org.dromara.survey.collect.service.IAnswerService;
import org.dromara.survey.collect.service.dto.AnswerDetailDto;
import org.dromara.survey.collect.service.dto.AnswerExportDto;
import org.dromara.survey.collect.service.dto.AnswerMetricsDto;
import org.dromara.survey.collect.service.dto.AnswerQueryDto;
import org.dromara.survey.collect.service.dto.PoolStatsDto;
import org.dromara.survey.collect.service.dto.SurveyAnswerDto;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 回收数据（答卷查询 / 指标 / 池统计 / 导出 / 标记已处理）
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/web/survey/answer")
public class SurveyAnswerController extends BaseController {

    private final IAnswerService answerService;

    /**
     * 答卷分页
     */
    @SaCheckPermission("survey:answer:list")
    @GetMapping("/page")
    public TableDataInfo<AnswerVo> page(@Validated AnswerPageReqVo reqVo, PageQuery pageQuery) {
        Page<SurveyAnswerDto> page = answerService.page(AnswerConverter.toQueryDto(reqVo), pageQuery);
        return TableDataInfo.build(page.convert(AnswerConverter::toAnswerVo));
    }

    /**
     * 回收指标
     */
    @SaCheckPermission("survey:answer:list")
    @GetMapping("/metrics")
    public R<AnswerMetricsVo> metrics(@RequestParam Long surveyId) {
        AnswerMetricsDto dto = answerService.metrics(surveyId);
        return R.ok(AnswerConverter.toMetricsVo(dto));
    }

    /**
     * 回收池统计
     */
    @SaCheckPermission("survey:answer:list")
    @GetMapping("/pool-stats")
    public R<PoolStatsVo> poolStats(@RequestParam Long surveyId) {
        PoolStatsDto dto = answerService.poolStats(surveyId);
        return R.ok(AnswerConverter.toPoolStatsVo(dto));
    }

    /**
     * 答卷详情（按 handler.render 回显，业务键脱敏）
     */
    @SaCheckPermission("survey:answer:detail")
    @GetMapping("/{id}")
    public R<AnswerDetailVo> detail(@PathVariable Long id) {
        AnswerDetailDto detail = answerService.answerDetail(id, false);
        return R.ok(AnswerConverter.toDetailVo(detail));
    }

    /**
     * 查看原始业务ID（院级管理员，写审计日志）
     */
    @SaCheckPermission("survey:answer:raw")
    @Log(title = "答卷管理", businessType = BusinessType.OTHER, excludeParamNames = {"id"})
    @GetMapping("/{id}/raw-biz-key")
    public R<String> rawBizKey(@PathVariable Long id) {
        return R.ok(answerService.rawBizKey(id));
    }

    /**
     * 标记已处理
     */
    @SaCheckPermission("survey:answer:edit")
    @Log(title = "答卷管理", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/mark-processed")
    public R<Void> markProcessed(@PathVariable Long id) {
        answerService.markProcessed(id);
        return R.ok();
    }

    /**
     * 导出（不含 IP；匿名 / 业务键脱敏）
     */
    @SaCheckPermission("survey:answer:export")
    @Log(title = "答卷管理", businessType = BusinessType.EXPORT)
    @GetMapping("/export")
    public void export(AnswerPageReqVo reqVo, HttpServletResponse response) {
        List<AnswerExportDto> list = answerService.exportList(AnswerConverter.toQueryDto(reqVo));
        ExcelUtil.exportExcel(AnswerConverter.toExportVoList(list), "答卷数据", AnswerExportVo.class, response);
    }
}
