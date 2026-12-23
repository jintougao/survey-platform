package org.dromara.survey.collect.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.survey.collect.domain.vo.EmployeeImportResultVo;
import org.dromara.survey.collect.domain.SurveyEmployee;
import org.dromara.survey.collect.domain.SurveyPatient;
import org.dromara.survey.collect.mapper.SurveyAnswerMapper;
import org.dromara.survey.collect.mapper.SurveyEmployeeMapper;
import org.dromara.survey.collect.mapper.SurveyPatientMapper;
import org.dromara.survey.collect.service.IObjectService;
import org.dromara.survey.collect.domain.dto.SurveyAnswerDto;
import org.dromara.survey.collect.domain.dto.SurveyEmployeeDto;
import org.dromara.survey.collect.domain.dto.SurveyPatientDto;
import org.dromara.common.core.exception.ServiceException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 对象中心服务实现
 */
@Service
@RequiredArgsConstructor
public class ObjectServiceImpl implements IObjectService {

    private final SurveyPatientMapper patientMapper;
    private final SurveyEmployeeMapper employeeMapper;
    private final SurveyAnswerMapper answerMapper;

    /**
     * 分页查询患者档案
     */
    @Override
    public Page<SurveyPatientDto> patientPage(SurveyPatientDto query, PageQuery pageQuery) {
        QueryWrapper<SurveyPatient> wrapper = new QueryWrapper<>();
        if (query != null) {
            wrapper.like(StringUtils.isNotBlank(query.getPatientNo()), "patient_no", query.getPatientNo());
            wrapper.like(StringUtils.isNotBlank(query.getNameMasked()), "name_masked", query.getNameMasked());
        }
        wrapper.orderByDesc("id");
        Page<SurveyPatient> page = patientMapper.selectPage(pageQuery.build(), wrapper);
        Page<SurveyPatientDto> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        List<SurveyPatientDto> records = new ArrayList<>();
        for (SurveyPatient p : page.getRecords()) {
            records.add(MapstructUtils.convert(p, SurveyPatientDto.class));
        }
        result.setRecords(records);
        return result;
    }

    /**
     * 查询患者档案详情
     */
    @Override
    public SurveyPatientDto patientGet(Long id) {
        SurveyPatient patient = patientMapper.selectById(id);
        if (patient == null) {
            throw new ServiceException("患者档案不存在");
        }
        return MapstructUtils.convert(patient, SurveyPatientDto.class);
    }

    /**
     * 查询患者历史答卷（按用户ID关联）
     */
    @Override
    public List<SurveyAnswerDto> patientAnswers(Long id) {
        SurveyPatient patient = patientMapper.selectById(id);
        if (patient == null) {
            throw new ServiceException("患者档案不存在");
        }
        if (patient.getUserId() == null) {
            return List.of();
        }
        List<SurveyAnswerDto> result = new ArrayList<>();
        answerMapper.selectList(Wrappers.<org.dromara.survey.collect.domain.SurveyAnswer>lambdaQuery()
            .eq(org.dromara.survey.collect.domain.SurveyAnswer::getUserId, patient.getUserId())
            .eq(org.dromara.survey.collect.domain.SurveyAnswer::getEnable, 0)
            .eq(org.dromara.survey.collect.domain.SurveyAnswer::getStatus, 1)
            .orderByDesc(org.dromara.survey.collect.domain.SurveyAnswer::getSubmitTime))
            .forEach(a -> result.add(MapstructUtils.convert(a, SurveyAnswerDto.class)));
        return result;
    }

    /**
     * 分页查询员工档案
     */
    @Override
    public Page<SurveyEmployeeDto> employeePage(SurveyEmployeeDto query, PageQuery pageQuery) {
        QueryWrapper<SurveyEmployee> wrapper = new QueryWrapper<>();
        if (query != null) {
            wrapper.like(StringUtils.isNotBlank(query.getEmpNo()), "emp_no", query.getEmpNo());
            wrapper.like(StringUtils.isNotBlank(query.getName()), "name", query.getName());
            wrapper.eq(query.getDeptId() != null, "dept_id", query.getDeptId());
            wrapper.eq(query.getStatus() != null, "status", query.getStatus());
        }
        wrapper.orderByAsc("dept_id").orderByAsc("emp_no");
        Page<SurveyEmployee> page = employeeMapper.selectPage(pageQuery.build(), wrapper);
        Page<SurveyEmployeeDto> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        List<SurveyEmployeeDto> records = new ArrayList<>();
        for (SurveyEmployee e : page.getRecords()) {
            records.add(MapstructUtils.convert(e, SurveyEmployeeDto.class));
        }
        result.setRecords(records);
        return result;
    }

    /**
     * 查询员工所在科室的历史答卷（按科室ID关联）
     */
    @Override
    public List<SurveyAnswerDto> employeeAnswers(Long id) {
        SurveyEmployee employee = employeeMapper.selectById(id);
        if (employee == null) {
            throw new ServiceException("员工档案不存在");
        }
        List<SurveyAnswerDto> result = new ArrayList<>();
        answerMapper.selectList(Wrappers.<org.dromara.survey.collect.domain.SurveyAnswer>lambdaQuery()
            .eq(org.dromara.survey.collect.domain.SurveyAnswer::getEnable, 0)
            .eq(org.dromara.survey.collect.domain.SurveyAnswer::getStatus, 1)
            .eq(org.dromara.survey.collect.domain.SurveyAnswer::getDeptId, employee.getDeptId())
            .orderByDesc(org.dromara.survey.collect.domain.SurveyAnswer::getSubmitTime))
            .forEach(a -> result.add(MapstructUtils.convert(a, SurveyAnswerDto.class)));
        return result;
    }

    /** 批量导入员工档案（一行一条：工号,姓名,科室名称,岗位,职称,手机号；已存在按工号更新） */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public EmployeeImportResultVo importEmployees(String content) {
        EmployeeImportResultVo result = new EmployeeImportResultVo();
        result.setTotal(0);
        result.setInserted(0);
        result.setUpdated(0);
        result.setSkipped(0);
        if (StringUtils.isBlank(content)) {
            return result;
        }
        Date now = new Date();
        Long userId = LoginHelper.getUserId();
        for (String line : content.split("\\r?\\n")) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("工号")) {
                continue;
            }
            result.setTotal(result.getTotal() + 1);
            String[] parts = trimmed.split("[,，\\t]+");
            if (parts.length < 2 || StringUtils.isBlank(parts[0])) {
                result.setSkipped(result.getSkipped() + 1);
                continue;
            }
            String empNo = parts[0].trim();
            SurveyEmployee exist = employeeMapper.selectOne(Wrappers.<SurveyEmployee>lambdaQuery()
                .eq(SurveyEmployee::getEmpNo, empNo).last("limit 1"));
            SurveyEmployee entity = exist == null ? new SurveyEmployee() : exist;
            entity.setEmpNo(empNo);
            entity.setName(parts.length > 1 ? parts[1].trim() : null);
            entity.setDeptName(parts.length > 2 ? parts[2].trim() : null);
            entity.setPostName(parts.length > 3 ? parts[3].trim() : null);
            entity.setTitle(parts.length > 4 ? parts[4].trim() : null);
            entity.setPhone(parts.length > 5 ? parts[5].trim() : null);
            entity.setSyncTime(now);
            entity.setUpdater(userId);
            entity.setUpdateTime(now);
            if (exist == null) {
                entity.setStatus(0);
                entity.setAnswerCount(0);
                entity.setCreator(userId);
                entity.setCreateTime(now);
                employeeMapper.insert(entity);
                result.setInserted(result.getInserted() + 1);
            } else {
                employeeMapper.updateById(entity);
                result.setUpdated(result.getUpdated() + 1);
            }
        }
        return result;
    }
}
