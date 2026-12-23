package org.dromara.survey.collect.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.collect.domain.vo.EmployeeImportResultVo;
import org.dromara.survey.collect.domain.dto.SurveyAnswerDto;
import org.dromara.survey.collect.domain.dto.SurveyEmployeeDto;
import org.dromara.survey.collect.domain.dto.SurveyPatientDto;

import java.util.List;

/**
 * 调研对象中心（患者档案 / 员工档案）
 */
public interface IObjectService {

    /**
     * 分页查询患者档案
     */
    Page<SurveyPatientDto> patientPage(SurveyPatientDto query, PageQuery pageQuery);

    /**
     * 查询患者档案详情
     */
    SurveyPatientDto patientGet(Long id);

    /**
     * 查询患者的历史答卷
     */
    List<SurveyAnswerDto> patientAnswers(Long id);

    /**
     * 分页查询员工档案
     */
    Page<SurveyEmployeeDto> employeePage(SurveyEmployeeDto query, PageQuery pageQuery);

    /**
     * 查询员工的历史答卷
     */
    List<SurveyAnswerDto> employeeAnswers(Long id);

    /** 批量导入员工档案（一行一条：工号,姓名,科室名称,岗位,职称,手机号；已存在按工号更新） */
    EmployeeImportResultVo importEmployees(String content);
}
