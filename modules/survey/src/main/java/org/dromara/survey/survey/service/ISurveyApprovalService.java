package org.dromara.survey.survey.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.survey.survey.domain.dto.ApprovalDto;
import org.dromara.survey.survey.domain.dto.ApprovalStatDto;
import org.dromara.survey.survey.domain.dto.ApprovalStatQueryDto;
import org.dromara.survey.survey.domain.dto.ApprovalSubmitResultDto;
import org.dromara.survey.survey.domain.dto.ApprovalTaskDto;
import org.dromara.survey.survey.domain.dto.ApprovalTaskQueryDto;
import org.dromara.survey.survey.domain.dto.ApprovalTaskRecordDto;
import org.dromara.survey.survey.domain.dto.VersionApprovalBriefDto;

import java.util.List;

/**
 * 问卷审批服务（提交 / 同意 / 驳回 / 撤回 / 版本审批记录）
 */
public interface ISurveyApprovalService {

    /**
     * 提交版本审批（提交人为当前层审批人时自动通过该层）
     */
    ApprovalSubmitResultDto submit(Long versionId, String submitNote);

    /**
     * 审批通过当前任务
     */
    void approve(Long taskId, String comment);

    /**
     * 审批驳回当前任务
     */
    void reject(Long taskId, String comment);

    /**
     * 撤回审批单
     */
    void withdraw(Long approvalId);

    /**
     * 查询版本的全部审批记录
     */
    List<ApprovalDto> listByVersion(Long versionId);

    /**
     * 查询当前用户的待办审批任务
     */
    List<ApprovalTaskDto> myPendingTasks();

    /**
     * 审批任务/记录分页查询：支持待办(todo)/已办(done)/所有审批记录(all)
     * <p>支持关键字（问卷名称/审批号/提交人）模糊查询及部门、提交人、审批时间、审批状态过滤。</p>
     *
     * @param query     查询条件
     * @param pageQuery 分页参数
     * @return 审批任务/记录分页（元素为 DTO）
     */
    Page<ApprovalTaskRecordDto> taskPage(ApprovalTaskQueryDto query, PageQuery pageQuery);

    /**
     * 审批数据统计：待我处理数 / 我已处理数 / 全部审批中数 / 全部审批通过数（支持按创建时间范围过滤）
     */
    ApprovalStatDto statistics(ApprovalStatQueryDto query);

    /**
     * 查询问卷各版本最近一次审批的审批人与审批时间
     */
    List<VersionApprovalBriefDto> listLatestApprovalBriefs(Long surveyId);
}
