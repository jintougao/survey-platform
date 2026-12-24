package org.dromara.survey.survey.converter;

import org.dromara.survey.survey.domain.vo.ApprovalFlowVo;
import org.dromara.survey.survey.domain.vo.ApprovalStatQueryVo;
import org.dromara.survey.survey.domain.vo.ApprovalStatVo;
import org.dromara.survey.survey.domain.vo.ApprovalSubmitResultVo;
import org.dromara.survey.survey.domain.vo.ApprovalTaskQueryVo;
import org.dromara.survey.survey.domain.vo.ApprovalTaskRecordVo;
import org.dromara.survey.survey.domain.vo.ApprovalTaskVo;
import org.dromara.survey.survey.domain.vo.ApprovalVo;
import org.dromara.survey.survey.domain.dto.ApprovalDto;
import org.dromara.survey.survey.domain.dto.ApprovalFlowDto;
import org.dromara.survey.survey.domain.dto.ApprovalStatDto;
import org.dromara.survey.survey.domain.dto.ApprovalStatQueryDto;
import org.dromara.survey.survey.domain.dto.ApprovalSubmitResultDto;
import org.dromara.survey.survey.domain.dto.ApprovalTaskDto;
import org.dromara.survey.survey.domain.dto.ApprovalTaskQueryDto;
import org.dromara.survey.survey.domain.dto.ApprovalTaskRecordDto;

import java.util.ArrayList;
import java.util.List;

/**
 * 审批域 VO ↔ DTO 转换器（字段较少，手工映射）
 */
public final class ApprovalConverter {

    /**
     * 私有构造，工具类禁止实例化
     */
    private ApprovalConverter() {
    }

    /**
     * 审批流程设置 VO 转 DTO
     */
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

    /**
     * 审批流程设置 DTO 转 VO
     */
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

    /**
     * 审批任务 DTO 转 VO
     */
    public static ApprovalTaskVo toTaskVo(ApprovalTaskDto dto) {
        ApprovalTaskVo vo = new ApprovalTaskVo();
        if (dto == null) {
            return vo;
        }
        vo.setId(dto.getId());
        vo.setApprovalId(dto.getApprovalId());
        vo.setLevelNo(dto.getLevelNo());
        vo.setLevelLabel(levelLabel(dto.getLevelNo()));
        vo.setTaskMode(dto.getTaskMode());
        vo.setRequiredRoleKey(dto.getRequiredRoleKey());
        vo.setOrgScope(dto.getOrgScope());
        vo.setOrgId(dto.getOrgId());
        vo.setOrgName(dto.getOrgName());
        vo.setAssigneeId(dto.getAssigneeId());
        vo.setAssigneeName(dto.getAssigneeName());
        vo.setStatus(dto.getStatus());
        vo.setStatusLabel(taskStatusLabel(dto.getStatus()));
        vo.setActTime(dto.getActTime());
        vo.setComment(dto.getComment());
        vo.setCreateTime(dto.getCreateTime());
        return vo;
    }

    /**
     * 审批实例 DTO 转 VO
     */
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
        vo.setStatusLabel(approvalStatusLabel(dto.getStatus()));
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

    /**
     * 审批实例 DTO 列表转 VO 列表
     */
    public static List<ApprovalVo> toVoList(List<ApprovalDto> list) {
        List<ApprovalVo> result = new ArrayList<>();
        if (list != null) {
            list.forEach(d -> result.add(toVo(d)));
        }
        return result;
    }

    /**
     * 提交审批结果 DTO 转 VO
     */
    public static ApprovalSubmitResultVo toResultVo(ApprovalSubmitResultDto dto) {
        ApprovalSubmitResultVo vo = new ApprovalSubmitResultVo();
        if (dto != null) {
            vo.setApprovalId(dto.getApprovalId());
            vo.setVersionStatus(dto.getVersionStatus());
            vo.setAutoPassed(dto.getAutoPassed());
        }
        return vo;
    }

    /**
     * 审批数据统计查询 VO 转 DTO
     */
    public static ApprovalStatQueryDto toStatQueryDto(ApprovalStatQueryVo vo) {
        ApprovalStatQueryDto dto = new ApprovalStatQueryDto();
        if (vo != null) {
            dto.setCreateTimeStart(vo.getCreateTimeStart());
            dto.setCreateTimeEnd(vo.getCreateTimeEnd());
        }
        return dto;
    }

    /**
     * 审批数据统计 DTO 转 VO
     */
    public static ApprovalStatVo toStatVo(ApprovalStatDto dto) {
        ApprovalStatVo vo = new ApprovalStatVo();
        if (dto != null) {
            vo.setMyPendingCount(dto.getMyPendingCount());
            vo.setMyHandledCount(dto.getMyHandledCount());
            vo.setTotalApprovingCount(dto.getTotalApprovingCount());
            vo.setTotalApprovedCount(dto.getTotalApprovedCount());
        }
        return vo;
    }

    /**
     * 审批任务/记录查询 VO 转 DTO
     */
    public static ApprovalTaskQueryDto toTaskQueryDto(ApprovalTaskQueryVo vo) {
        ApprovalTaskQueryDto dto = new ApprovalTaskQueryDto();
        if (vo == null) {
            return dto;
        }
        dto.setScope(vo.getScope());
        dto.setKeyword(vo.getKeyword());
        dto.setDeptId(vo.getDeptId());
        dto.setDeptName(vo.getDeptName());
        dto.setSubmitterId(vo.getSubmitterId());
        dto.setSubmitterName(vo.getSubmitterName());
        dto.setSubmitTimeStart(vo.getSubmitTimeStart());
        dto.setSubmitTimeEnd(vo.getSubmitTimeEnd());
        dto.setActTimeStart(vo.getActTimeStart());
        dto.setActTimeEnd(vo.getActTimeEnd());
        dto.setStatus(vo.getStatus());
        return dto;
    }

    /**
     * 审批任务/记录 DTO 转 VO
     */
    public static ApprovalTaskRecordVo toTaskRecordVo(ApprovalTaskRecordDto dto) {
        ApprovalTaskRecordVo vo = new ApprovalTaskRecordVo();
        if (dto == null) {
            return vo;
        }
        vo.setApprovalId(dto.getApprovalId());
        vo.setSurveyId(dto.getSurveyId());
        vo.setVersionId(dto.getVersionId());
        vo.setVersionNo(dto.getVersionNo());
        vo.setTitle(dto.getTitle());
        vo.setSubmitterId(dto.getSubmitterId());
        vo.setSubmitterName(dto.getSubmitterName());
        vo.setDeptId(dto.getDeptId());
        vo.setDeptName(dto.getDeptName());
        vo.setSubmitNote(dto.getSubmitNote());
        vo.setSubmitSeq(dto.getSubmitSeq());
        vo.setSubmitTime(dto.getSubmitTime());
        vo.setFinishTime(dto.getFinishTime());
        vo.setStatus(dto.getStatus());
        vo.setStatusLabel(approvalStatusLabel(dto.getStatus()));
        vo.setCurrentApprovalStatus(dto.getCurrentApprovalStatus());
        vo.setCurrentApprovalStatusLabel(dto.getCurrentApprovalStatusLabel());
        vo.setCurrentLevel(dto.getCurrentLevel());
        vo.setTotalLevels(dto.getTotalLevels());
        vo.setTaskId(dto.getTaskId());
        vo.setLevelNo(dto.getLevelNo());
        vo.setTaskMode(dto.getTaskMode());
        vo.setRequiredRoleKey(dto.getRequiredRoleKey());
        vo.setTaskStatus(dto.getTaskStatus());
        vo.setTaskStatusLabel(taskStatusLabel(dto.getTaskStatus()));
        vo.setAssigneeId(dto.getAssigneeId());
        vo.setAssigneeName(dto.getAssigneeName());
        vo.setActTime(dto.getActTime());
        vo.setComment(dto.getComment());
        vo.setTaskCreateTime(dto.getTaskCreateTime());
        return vo;
    }

    /**
     * 审批层级中文名
     */
    private static String levelLabel(Integer levelNo) {
        if (levelNo == null) {
            return "";
        }
        return switch (levelNo) {
            case 1 -> "科室审批";
            case 2 -> "院级审批";
            default -> "第" + levelNo + "级审批";
        };
    }

    /**
     * 审批状态中文名
     */
    private static String approvalStatusLabel(Integer status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case 0 -> "审批中";
            case 1 -> "已通过";
            case 2 -> "已驳回";
            case 3 -> "已撤销";
            default -> "";
        };
    }

    /**
     * 审批任务状态中文名
     */
    private static String taskStatusLabel(Integer status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case 0 -> "待处理";
            case 1 -> "已通过";
            case 2 -> "已驳回";
            case 3 -> "已失效";
            default -> "";
        };
    }
}
