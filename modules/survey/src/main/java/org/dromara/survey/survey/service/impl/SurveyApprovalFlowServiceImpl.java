package org.dromara.survey.survey.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.support.utils.SurveyAuditHelper;
import org.dromara.survey.survey.domain.SurveyApprovalFlow;
import org.dromara.survey.survey.mapper.SurveyApprovalFlowMapper;
import org.dromara.survey.survey.service.ISurveyApprovalFlowService;
import org.dromara.survey.survey.domain.dto.ApprovalFlowDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 审批流程设置服务实现
 */
@Service
@RequiredArgsConstructor
public class SurveyApprovalFlowServiceImpl implements ISurveyApprovalFlowService {

    private final SurveyApprovalFlowMapper baseMapper;

    /**
     * 分页查询审批流程设置（排除已删除）
     */
    @Override
    public Page<ApprovalFlowDto> page(ApprovalFlowDto query, PageQuery pageQuery) {
        Page<SurveyApprovalFlow> page = baseMapper.selectPage(pageQuery.build(), buildQueryWrapper(query));
        // 分页实体转 DTO
        Page<ApprovalFlowDto> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream().map(this::toDto).toList());
        return result;
    }

    /**
     * 构建审批流程查询条件
     */
    private LambdaQueryWrapper<SurveyApprovalFlow> buildQueryWrapper(ApprovalFlowDto query) {
        LambdaQueryWrapper<SurveyApprovalFlow> lqw = Wrappers.lambdaQuery();
        // 排除逻辑删除（status=9）
        lqw.ne(SurveyApprovalFlow::getStatus, 9);
        if (query != null) {
            lqw.eq(query.getId() != null, SurveyApprovalFlow::getId, query.getId());
            lqw.eq(query.getDeptId() != null, SurveyApprovalFlow::getDeptId, query.getDeptId());
            lqw.like(StringUtils.isNotBlank(query.getDeptName()), SurveyApprovalFlow::getDeptName, query.getDeptName());
            lqw.eq(query.getLevel1ApproverType() != null, SurveyApprovalFlow::getLevel1ApproverType, query.getLevel1ApproverType());
            lqw.like(StringUtils.isNotBlank(query.getLevel1ApproverValue()), SurveyApprovalFlow::getLevel1ApproverValue, query.getLevel1ApproverValue());
            lqw.eq(query.getLevel2ApproverType() != null, SurveyApprovalFlow::getLevel2ApproverType, query.getLevel2ApproverType());
            lqw.like(StringUtils.isNotBlank(query.getLevel2ApproverValue()), SurveyApprovalFlow::getLevel2ApproverValue, query.getLevel2ApproverValue());
            lqw.eq(query.getTimeoutHours() != null, SurveyApprovalFlow::getTimeoutHours, query.getTimeoutHours());
            lqw.eq(query.getRemindFlag() != null, SurveyApprovalFlow::getRemindFlag, query.getRemindFlag());
            lqw.eq(query.getStatus() != null, SurveyApprovalFlow::getStatus, query.getStatus());
            lqw.eq(query.getCreateTime() != null, SurveyApprovalFlow::getCreateTime, query.getCreateTime());
            lqw.eq(query.getUpdateTime() != null, SurveyApprovalFlow::getUpdateTime, query.getUpdateTime());
        }
        lqw.orderByAsc(SurveyApprovalFlow::getDeptId);
        return lqw;
    }

    /**
     * 新建审批流程设置（校验审批人配置与科室唯一性）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void create(ApprovalFlowDto dto) {
        // 校验审批人配置与科室唯一性，补齐默认状态与超时小时
        validate(dto);
        checkDeptUnique(dto.getDeptId(), null);
        SurveyApprovalFlow entity = new SurveyApprovalFlow();
        apply(entity, dto);
        if (entity.getStatus() == null) {
            entity.setStatus(0);
        }
        if (entity.getTimeoutHours() == null) {
            entity.setTimeoutHours(24);
        }
        SurveyAuditHelper.fillCreate(entity);
        baseMapper.insert(entity);
    }

    /**
     * 修改审批流程设置
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(ApprovalFlowDto dto) {
        if (dto == null || dto.getId() == null) {
            throw new ServiceException("流程ID不能为空");
        }
        SurveyApprovalFlow entity = baseMapper.selectById(dto.getId());
        // 校验存在且未删除
        if (entity == null || Integer.valueOf(9).equals(entity.getStatus())) {
            throw new ServiceException("审批流程不存在");
        }
        validate(dto);
        // 校验配置与科室唯一性（排除自身）
        checkDeptUnique(dto.getDeptId(), dto.getId());
        apply(entity, dto);
        SurveyAuditHelper.fillUpdate(entity);
        baseMapper.updateById(entity);
    }

    /**
     * 逻辑删除审批流程设置
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        for (Long id : ids) {
            SurveyApprovalFlow entity = baseMapper.selectById(id);
            if (entity == null) {
                continue;
            }
            // 逐条逻辑删除置 status=9
            entity.setStatus(9);
            SurveyAuditHelper.fillUpdate(entity);
            baseMapper.updateById(entity);
        }
    }

    /**
     * 解析生效审批流程（优先科室配置，其次全局默认配置）
     */
    @Override
    public ApprovalFlowDto resolveActiveFlow(Long deptId) {
        SurveyApprovalFlow flow = null;
        // 优先按科室匹配启用流程
        if (deptId != null) {
            flow = baseMapper.selectOne(Wrappers.<SurveyApprovalFlow>lambdaQuery()
                .eq(SurveyApprovalFlow::getDeptId, deptId)
                .eq(SurveyApprovalFlow::getStatus, 0)
                .last("limit 1"));
        }
        // 无科室配置时回退全局默认流程（dept_id 为空）
        if (flow == null) {
            flow = baseMapper.selectOne(Wrappers.<SurveyApprovalFlow>lambdaQuery()
                .isNull(SurveyApprovalFlow::getDeptId)
                .eq(SurveyApprovalFlow::getStatus, 0)
                .last("limit 1"));
        }
        return flow == null ? null : toDto(flow);
    }

    /**
     * 校验审批流程配置（审批人类型与取值必填）
     */
    private void validate(ApprovalFlowDto dto) {
        if (dto == null) {
            throw new ServiceException("审批流程不能为空");
        }
        // 两级审批人类型仅支持 1（角色）/2（指定用户）且取值必填
        if (dto.getLevel1ApproverType() == null || dto.getLevel1ApproverType() != 1 && dto.getLevel1ApproverType() != 2) {
            throw new ServiceException("一级审批人类型非法");
        }
        if (dto.getLevel2ApproverType() == null || dto.getLevel2ApproverType() != 1 && dto.getLevel2ApproverType() != 2) {
            throw new ServiceException("二级审批人类型非法");
        }
        if (StringUtils.isBlank(dto.getLevel1ApproverValue())) {
            throw new ServiceException("一级审批人不能为空");
        }
        if (StringUtils.isBlank(dto.getLevel2ApproverValue())) {
            throw new ServiceException("二级审批人不能为空");
        }
    }

    /**
     * 校验指定科室未配置其他有效审批流程
     */
    private void checkDeptUnique(Long deptId, Long excludeId) {
        if (deptId == null) {
            return;
        }
        // 同科室仅允许存在一条未删除流程
        LambdaQueryWrapper<SurveyApprovalFlow> lqw = Wrappers.<SurveyApprovalFlow>lambdaQuery()
            .eq(SurveyApprovalFlow::getDeptId, deptId)
            .ne(SurveyApprovalFlow::getStatus, 9);
        if (excludeId != null) {
            lqw.ne(SurveyApprovalFlow::getId, excludeId);
        }
        if (baseMapper.selectCount(lqw) > 0) {
            throw new ServiceException("该科室已配置审批流程");
        }
    }

    /**
     * 将 DTO 字段写入审批流程实体
     */
    private void apply(SurveyApprovalFlow entity, ApprovalFlowDto dto) {
        entity.setDeptId(dto.getDeptId());
        entity.setDeptName(dto.getDeptName());
        entity.setLevel1ApproverType(dto.getLevel1ApproverType());
        entity.setLevel1ApproverValue(dto.getLevel1ApproverValue());
        entity.setLevel2ApproverType(dto.getLevel2ApproverType());
        entity.setLevel2ApproverValue(dto.getLevel2ApproverValue());
        if (dto.getTimeoutHours() != null) {
            entity.setTimeoutHours(dto.getTimeoutHours());
        }
        if (dto.getRemindFlag() != null) {
            entity.setRemindFlag(dto.getRemindFlag());
        }
        if (dto.getStatus() != null) {
            entity.setStatus(dto.getStatus());
        }
    }

    /**
     * 审批流程实体转 DTO
     */
    private ApprovalFlowDto toDto(SurveyApprovalFlow entity) {
        ApprovalFlowDto dto = new ApprovalFlowDto();
        dto.setId(entity.getId());
        dto.setDeptId(entity.getDeptId());
        dto.setDeptName(entity.getDeptName());
        dto.setLevel1ApproverType(entity.getLevel1ApproverType());
        dto.setLevel1ApproverValue(entity.getLevel1ApproverValue());
        dto.setLevel2ApproverType(entity.getLevel2ApproverType());
        dto.setLevel2ApproverValue(entity.getLevel2ApproverValue());
        dto.setTimeoutHours(entity.getTimeoutHours());
        dto.setRemindFlag(entity.getRemindFlag());
        dto.setStatus(entity.getStatus());
        dto.setCreateTime(entity.getCreateTime());
        dto.setUpdateTime(entity.getUpdateTime());
        return dto;
    }
}
