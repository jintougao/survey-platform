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
import org.dromara.survey.support.crud.VoConverter;
import org.dromara.survey.analysis.controller.web.vo.SurveyImportBatchVo;
import org.dromara.survey.analysis.service.ISurveyImportBatchService;
import org.dromara.survey.analysis.service.dto.SurveyImportBatchDto;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 数据导入批次
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/web/import/batch")
public class SurveyImportBatchController extends BaseController {

    private final ISurveyImportBatchService surveyImportBatchService;

    /**
     * 分页
     */
    @SaCheckPermission("survey:import:list")
    @GetMapping("/page")
    public TableDataInfo<SurveyImportBatchVo> page(SurveyImportBatchVo reqVo, PageQuery pageQuery) {
        Page<SurveyImportBatchDto> page = surveyImportBatchService.page(VoConverter.toDto(reqVo, SurveyImportBatchDto.class), pageQuery);
        return TableDataInfo.build(page.convert(dto -> VoConverter.toVo(dto, SurveyImportBatchVo.class)));
    }

    /**
     * 详情
     */
    @SaCheckPermission("survey:import:list")
    @GetMapping("/{id}")
    public R<SurveyImportBatchVo> getInfo(@PathVariable Long id) {
        return R.ok(VoConverter.toVo(surveyImportBatchService.get(id), SurveyImportBatchVo.class));
    }
}
