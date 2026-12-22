package org.dromara.survey.survey.converter;

import org.dromara.survey.survey.controller.web.vo.ApprovalFlowVo;
import org.dromara.survey.survey.controller.web.vo.ApprovalSubmitResultVo;
import org.dromara.survey.survey.controller.web.vo.ApprovalTaskVo;
import org.dromara.survey.survey.controller.web.vo.ApprovalVo;
import org.dromara.survey.survey.service.dto.ApprovalDto;
import org.dromara.survey.survey.service.dto.ApprovalFlowDto;
import org.dromara.survey.survey.service.dto.ApprovalSubmitResultDto;
import org.dromara.survey.survey.service.dto.ApprovalTaskDto;

import java.util.ArrayList;
import java.util.List;

/**
 * 审批域 VO ↔ DTO 转换器（字段较少，手工映射）
 */
public final class ApprovalConverter {

    private ApprovalConverter() {
    }

    public static ApprovalFlowDto toFlowDto(ApprovalFlowVo vo) {
        ApprovalFlowDto dto = new ApprovalFlowDto();
        if (vo == null) {
            return dto;
        }
        dto.setId(vo.getId());
        dto.setDeptId(vo.getDeptId());
        dto.setDeptName(vo.getDeptName());
        dto.setLevel1ApproverType(vo.getLevel1ApproverType());
        dto.setLevel1ApproverValue(vo.getLevel1ApproverValue());
        dto.setLevel2ApproverType(vo.getLevel2ApproverType());
        dto.setLevel2ApproverValue(vo.getLevel2ApproverValue());
        dto.setTimeoutHours(vo.getTimeoutHours());
        dto.setRemindFlag(vo.getRemindFlag());
        dto.setStatus(vo.getStatus());
        return dto;
    }

    public static ApprovalFlowVo toFlowVo(ApprovalFlowDto dto) {
        ApprovalFlowVo vo = new ApprovalFlowVo();
        if (dto == null) {
            return vo;
        }
        vo.setId(dto.getId());
        vo.setDeptId(dto.getDeptId());
        vo.setDeptName(dto.getDeptName());
        vo.setLevel1ApproverType(dto.getLevel1ApproverType());
        vo.setLevel1ApproverValue(dto.getLevel1ApproverValue());
        vo.setLevel2ApproverType(dto.getLevel2ApproverType());
        vo.setLevel2ApproverValue(dto.getLevel2ApproverValue());
        vo.setTimeoutHours(dto.getTimeoutHours());
        vo.setRemindFlag(dto.getRemindFlag());
        vo.setStatus(dto.getStatus());
        vo.setCreateTime(dto.getCreateTime());
        vo.setUpdateTime(dto.getUpdateTime());
        return vo;
    }

    public static ApprovalTaskVo toTaskVo(ApprovalTaskDto dto) {
        ApprovalTaskVo vo = new ApprovalTaskVo();
        if (dto == null) {
            return vo;
        }
        vo.setId(dto.getId());
        vo.setApprovalId(dto.getApprovalId());
        vo.setLevelNo(dto.getLevelNo());
        vo.setTaskMode(dto.getTaskMode());
        vo.setRequiredRoleKey(dto.getRequiredRoleKey());
        vo.setOrgScope(dto.getOrgScope());
        vo.setOrgId(dto.getOrgId());
        vo.setOrgName(dto.getOrgName());
        vo.setAssigneeId(dto.getAssigneeId());
        vo.setAssigneeName(dto.getAssigneeName());
        vo.setStatus(dto.getStatus());
        vo.setActTime(dto.getActTime());
        vo.setComment(dto.getComment());
        vo.setCreateTime(dto.getCreateTime());
        return vo;
    }

    public static ApprovalVo toVo(ApprovalDto dto) {
        ApprovalVo vo = new ApprovalVo();
        if (dto == null) {
            return vo;
        }
        vo.setId(dto.getId());
        vo.setSurveyId(dto.getSurveyId());
        vo.setVersionId(dto.getVersionId());
        vo.setVersionNo(dto.getVersionNo());
        vo.setTitle(dto.getTitle());
        vo.setStatus(dto.getStatus());
        vo.setFlowSnapshot(dto.getFlowSnapshot());
        vo.setCurrentLevel(dto.getCurrentLevel());
        vo.setTotalLevels(dto.getTotalLevels());
        vo.setOrgId(dto.getOrgId());
        vo.setOrgName(dto.getOrgName());
        vo.setSubmitterId(dto.getSubmitterId());
        vo.setSubmitterName(dto.getSubmitterName());
        vo.setSubmitNote(dto.getSubmitNote());
        vo.setSubmitSeq(dto.getSubmitSeq());
        vo.setSubmitTime(dto.getSubmitTime());
        vo.setFinishTime(dto.getFinishTime());
        vo.setCreateTime(dto.getCreateTime());
        List<ApprovalTaskVo> tasks = new ArrayList<>();
        if (dto.getTasks() != null) {
            dto.getTasks().forEach(t -> tasks.add(toTaskVo(t)));
        }
        vo.setTasks(tasks);
        return vo;
    }

    public static List<ApprovalVo> toVoList(List<ApprovalDto> list) {
        List<ApprovalVo> result = new ArrayList<>();
        if (list != null) {
            list.forEach(d -> result.add(toVo(d)));
        }
        return result;
    }

    public static ApprovalSubmitResultVo toResultVo(ApprovalSubmitResultDto dto) {
        ApprovalSubmitResultVo vo = new ApprovalSubmitResultVo();
        if (dto != null) {
            vo.setApprovalId(dto.getApprovalId());
            vo.setVersionStatus(dto.getVersionStatus());
            vo.setAutoPassed(dto.getAutoPassed());
        }
        return vo;
    }
}
