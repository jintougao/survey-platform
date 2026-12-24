package org.dromara.survey.collect.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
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
        return patientMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(query));
    }

    /**
     * 构建患者档案查询条件
     */
    private LambdaQueryWrapper<SurveyPatient> buildQueryWrapper(SurveyPatientDto query) {
        LambdaQueryWrapper<SurveyPatient> lqw = Wrappers.lambdaQuery();
        // 动态拼接非空查询条件，默认按主键倒序
        if (query != null) {
            lqw.eq(query.getId() != null, SurveyPatient::getId, query.getId());
            lqw.like(StringUtils.isNotBlank(query.getPatientNo()), SurveyPatient::getPatientNo, query.getPatientNo());
            lqw.like(StringUtils.isNotBlank(query.getNameMasked()), SurveyPatient::getNameMasked, query.getNameMasked());
            lqw.like(StringUtils.isNotBlank(query.getPhoneMasked()), SurveyPatient::getPhoneMasked, query.getPhoneMasked());
            lqw.eq(StringUtils.isNotBlank(query.getPhoneHash()), SurveyPatient::getPhoneHash, query.getPhoneHash());
            lqw.eq(query.getUserId() != null, SurveyPatient::getUserId, query.getUserId());
            lqw.eq(StringUtils.isNotBlank(query.getMergeKey()), SurveyPatient::getMergeKey, query.getMergeKey());
            lqw.eq(query.getSource() != null, SurveyPatient::getSource, query.getSource());
            lqw.eq(query.getAnswerCount() != null, SurveyPatient::getAnswerCount, query.getAnswerCount());
            lqw.eq(query.getLastAnswerTime() != null, SurveyPatient::getLastAnswerTime, query.getLastAnswerTime());
        }
        lqw.orderByDesc(SurveyPatient::getId);
        return lqw;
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
        // 档案未关联用户时无历史答卷可查
        if (patient.getUserId() == null) {
            return List.of();
        }
        // 仅取正常状态（status=1）且未删除（enable=0）的答卷，按提交时间倒序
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
        return employeeMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(query));
    }

    /**
     * 构建员工档案查询条件
     */
    private LambdaQueryWrapper<SurveyEmployee> buildQueryWrapper(SurveyEmployeeDto query) {
        LambdaQueryWrapper<SurveyEmployee> lqw = Wrappers.lambdaQuery();
        // 动态拼接非空查询条件，按科室与工号升序
        if (query != null) {
            lqw.eq(query.getId() != null, SurveyEmployee::getId, query.getId());
            lqw.like(StringUtils.isNotBlank(query.getEmpNo()), SurveyEmployee::getEmpNo, query.getEmpNo());
            lqw.like(StringUtils.isNotBlank(query.getName()), SurveyEmployee::getName, query.getName());
            lqw.eq(query.getDeptId() != null, SurveyEmployee::getDeptId, query.getDeptId());
            lqw.like(StringUtils.isNotBlank(query.getDeptName()), SurveyEmployee::getDeptName, query.getDeptName());
            lqw.like(StringUtils.isNotBlank(query.getPostName()), SurveyEmployee::getPostName, query.getPostName());
            lqw.like(StringUtils.isNotBlank(query.getTitle()), SurveyEmployee::getTitle, query.getTitle());
            lqw.like(StringUtils.isNotBlank(query.getPhone()), SurveyEmployee::getPhone, query.getPhone());
            lqw.eq(query.getStatus() != null, SurveyEmployee::getStatus, query.getStatus());
            lqw.eq(query.getAnswerCount() != null, SurveyEmployee::getAnswerCount, query.getAnswerCount());
            lqw.eq(query.getSyncTime() != null, SurveyEmployee::getSyncTime, query.getSyncTime());
        }
        lqw.orderByAsc(SurveyEmployee::getDeptId).orderByAsc(SurveyEmployee::getEmpNo);
        return lqw;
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
        // 按员工所在科室关联历史答卷（仅正常状态、未删除）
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
        // 逐行解析：忽略空行与表头行，兼容中英文逗号及制表符分隔
        for (String line : content.split("\\r?\\n")) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("工号")) {
                continue;
            }
            result.setTotal(result.getTotal() + 1);
            String[] parts = trimmed.split("[,，\\t]+");
            // 至少包含工号与姓名，否则记为跳过
            if (parts.length < 2 || StringUtils.isBlank(parts[0])) {
                result.setSkipped(result.getSkipped() + 1);
                continue;
            }
            String empNo = parts[0].trim();
            // 按工号查找已有档案：存在则更新，不存在则新增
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
                // 新增档案：默认启用状态、答卷数清零并记录创建人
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
