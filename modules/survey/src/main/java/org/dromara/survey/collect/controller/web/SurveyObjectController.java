package org.dromara.survey.collect.controller.web;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.survey.collect.domain.vo.AnswerVo;
import org.dromara.survey.collect.domain.vo.EmployeeImportResultVo;
import org.dromara.survey.collect.domain.vo.SurveyEmployeeVo;
import org.dromara.survey.collect.domain.vo.SurveyPatientVo;
import org.dromara.survey.collect.converter.AnswerConverter;
import org.dromara.survey.collect.service.IObjectService;
import org.dromara.survey.collect.domain.dto.SurveyEmployeeDto;
import org.dromara.survey.collect.domain.dto.SurveyPatientDto;
import org.dromara.survey.support.crud.VoConverter;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import org.dromara.common.idempotent.annotation.RepeatSubmit;
import java.util.List;
import java.util.Map;

/**
 * 调研对象中心（患者档案 / 员工档案）
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/web/object")
public class SurveyObjectController extends BaseController {

    private final IObjectService objectService;

    /**
     * 分页查询患者档案列表
     */
    @SaCheckPermission("survey:object:patient:list")
    @GetMapping("/patient/page")
    public TableDataInfo<SurveyPatientVo> patientPage(SurveyPatientVo reqVo, PageQuery pageQuery) {
        Page<SurveyPatientDto> page = objectService.patientPage(VoConverter.toDto(reqVo, SurveyPatientDto.class), pageQuery);
        return TableDataInfo.build(page.convert(dto -> VoConverter.toVo(dto, SurveyPatientVo.class)));
    }

    /**
     * 查询患者档案详情
     */
    @SaCheckPermission("survey:object:patient:list")
    @GetMapping("/patient/{id}")
    public R<SurveyPatientVo> patientDetail(@PathVariable Long id) {
        return R.ok(VoConverter.toVo(objectService.patientGet(id), SurveyPatientVo.class));
    }

    /**
     * 查询患者的历史答卷列表
     */
    @SaCheckPermission("survey:object:patient:list")
    @GetMapping("/patient/{id}/answers")
    public R<List<AnswerVo>> patientAnswers(@PathVariable Long id) {
        return R.ok(AnswerConverter.toAnswerVoList(objectService.patientAnswers(id)));
    }

    /**
     * 分页查询员工档案列表
     */
    @SaCheckPermission("survey:object:employee:list")
    @GetMapping("/employee/page")
    public TableDataInfo<SurveyEmployeeVo> employeePage(SurveyEmployeeVo reqVo, PageQuery pageQuery) {
        Page<SurveyEmployeeDto> page = objectService.employeePage(VoConverter.toDto(reqVo, SurveyEmployeeDto.class), pageQuery);
        return TableDataInfo.build(page.convert(dto -> VoConverter.toVo(dto, SurveyEmployeeVo.class)));
    }

    /**
     * 查询员工的历史答卷列表
     */
    @SaCheckPermission("survey:object:employee:list")
    @GetMapping("/employee/{id}/answers")
    public R<List<AnswerVo>> employeeAnswers(@PathVariable Long id) {
        return R.ok(AnswerConverter.toAnswerVoList(objectService.employeeAnswers(id)));
    }

    /**
     * 批量导入员工档案
     */
    @SaCheckPermission("survey:object:employee:import")
    @Log(title = "员工档案", businessType = BusinessType.IMPORT)
    @RepeatSubmit()
    @PostMapping("/employee/import")
    public R<EmployeeImportResultVo> importEmployees(@RequestBody Map<String, String> body) {
        return R.ok(objectService.importEmployees(body == null ? null : body.get("content")));
    }
}
