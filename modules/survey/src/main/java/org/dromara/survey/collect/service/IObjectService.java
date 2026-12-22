package org.dromara.survey.collect.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.collect.controller.web.vo.EmployeeImportResultVo;
import org.dromara.survey.collect.service.dto.SurveyAnswerDto;
import org.dromara.survey.collect.service.dto.SurveyEmployeeDto;
import org.dromara.survey.collect.service.dto.SurveyPatientDto;

import java.util.List;

/**
 * 调研对象中心（患者档案 / 员工档案）
 */
public interface IObjectService {

    Page<SurveyPatientDto> patientPage(SurveyPatientDto query, PageQuery pageQuery);

    SurveyPatientDto patientGet(Long id);

    List<SurveyAnswerDto> patientAnswers(Long id);

    Page<SurveyEmployeeDto> employeePage(SurveyEmployeeDto query, PageQuery pageQuery);

    List<SurveyAnswerDto> employeeAnswers(Long id);

    /** 批量导入员工档案（一行一条：工号,姓名,科室名称,岗位,职称,手机号；已存在按工号更新） */
    EmployeeImportResultVo importEmployees(String content);
}
