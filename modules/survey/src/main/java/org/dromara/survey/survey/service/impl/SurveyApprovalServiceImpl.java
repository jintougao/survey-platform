package org.dromara.survey.survey.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.model.LoginUser;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.helper.DataPermissionHelper;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.system.domain.vo.SysRoleVo;
import org.dromara.system.domain.vo.SysUserVo;
import org.dromara.system.service.ISysRoleService;
import org.dromara.system.service.ISysUserService;
import org.dromara.survey.survey.event.SurveyPublishedEvent;
import org.dromara.survey.notification.service.ISurveyNotificationService;
import org.dromara.survey.survey.domain.SurveyApproval;
import org.dromara.survey.survey.domain.SurveyApprovalTask;
import org.dromara.survey.survey.domain.enums.ApprovalCurrentStatusEnum;
import org.dromara.survey.survey.domain.enums.VersionStatusEnum;
import org.dromara.survey.survey.mapper.SurveyApprovalMapper;
import org.dromara.survey.survey.mapper.SurveyApprovalTaskMapper;
import org.dromara.survey.survey.service.ISurveyApprovalFlowService;
import org.dromara.survey.survey.service.ISurveyApprovalService;
import org.dromara.survey.survey.service.ISurveyQuestionService;
import org.dromara.survey.survey.service.ISurveyService;
import org.dromara.survey.survey.service.ISurveyTextService;
import org.dromara.survey.survey.service.ISurveyVersionService;
import org.dromara.survey.survey.domain.dto.ApprovalDto;
import org.dromara.survey.survey.domain.dto.ApprovalFlowDto;
import org.dromara.survey.survey.domain.dto.ApprovalStatDto;
import org.dromara.survey.survey.domain.dto.ApprovalStatQueryDto;
import org.dromara.survey.survey.domain.dto.ApprovalSubmitResultDto;
import org.dromara.survey.survey.domain.dto.ApprovalTaskDto;
import org.dromara.survey.survey.domain.dto.ApprovalTaskQueryDto;
import org.dromara.survey.survey.domain.dto.ApprovalTaskRecordDto;
import org.dromara.survey.survey.domain.dto.SurveyDto;
import org.dromara.survey.survey.domain.dto.SurveyVersionDto;
import org.dromara.survey.survey.domain.dto.VersionApprovalBriefDto;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 问卷审批服务实现
 * <p>固定两级（科室领导 / 院级管理员），逐层激活；末级通过单事务切换生效版本；提交人=当前层审批人时该层自动通过。</p>
 */
@Service
@RequiredArgsConstructor
public class SurveyApprovalServiceImpl implements ISurveyApprovalService {

    private static final int APPROVAL_RUNNING = 0;
    private static final int APPROVAL_PASSED = 1;
    private static final int APPROVAL_REJECTED = 2;
    private static final int APPROVAL_WITHDRAWN = 3;
    private static final int TASK_PENDING = 0;
    private static final int TASK_PASSED = 1;
    private static final int TASK_REJECTED = 2;
    private static final int TASK_INVALID = 3;
    private static final String LEVEL1_ROLE = "dept_leader";
    private static final String LEVEL2_ROLE = "hospital_admin";
    /**
     * 版本最新一轮审批实例条件：同一 version_id 下取 submit_seq 最大、id 最大的一条
     */
    private static final String LATEST_APPROVAL_SQL =
        "not exists (select 1 from survey_approval latest "
            + "where latest.version_id = survey_approval.version_id "
            + "and (latest.submit_seq > survey_approval.submit_seq "
            + "or (latest.submit_seq = survey_approval.submit_seq and latest.id > survey_approval.id)))";

    private final SurveyApprovalMapper approvalMapper;
    private final SurveyApprovalTaskMapper taskMapper;
    private final ISysRoleService roleService;
    private final ISysUserService userService;
    private final ISurveyVersionService versionService;
    private final ISurveyQuestionService questionService;
    private final ISurveyService surveyService;
    private final ISurveyTextService textService;
    private final ISurveyApprovalFlowService flowService;
    private final ISurveyNotificationService notificationService;
    private final ApplicationEventPublisher eventPublisher;

    private record FlowNode(int level, String roleKey, List<Long> userIds, String orgScope, Long orgId, String orgName) {
    }

    /** 审批参与人快照：用于审批人匹配与自动通过落库（提交人身份在逐层激活时保持不变） */
    private record ApprovalActor(Long userId, String name, Set<String> roles, Long deptId) {
    }

    /**
     * 提交问卷版本审批（校验题目与译文完整性，生成审批实例与分层任务，提交人命中审批人时自动通过该层）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ApprovalSubmitResultDto submit(Long versionId, String submitNote) {
        LoginUser user = requireLoginUser();
        SurveyVersionDto version = versionService.getVersion(versionId);
        // 仅草稿或已驳回版本允许提交审批
        if (!VersionStatusEnum.DRAFT.getCode().equals(version.getStatus())
            && !VersionStatusEnum.REJECTED.getCode().equals(version.getStatus())) {
            throw new ServiceException("仅草稿或已驳回版本可提交审批");
        }
        // 版本至少存在一道启用题目才可提交
        long questionCount = questionService.countEnabledQuestions(versionId);
        if (questionCount == 0) {
            throw new ServiceException("请先添加题目");
        }
        // 同一版本不允许同时存在进行中的审批实例（内部唯一性校验忽略数据权限）
        Long running = DataPermissionHelper.ignore(() -> approvalMapper.selectCount(Wrappers.<SurveyApproval>lambdaQuery()
            .eq(SurveyApproval::getVersionId, versionId)
            .eq(SurveyApproval::getStatus, APPROVAL_RUNNING)));
        if (running != null && running > 0) {
            throw new ServiceException("该版本已有审批中的申请");
        }
        SurveyDto survey = surveyService.getBasic(version.getSurveyId());
        // §5.12 提交审批译文完整性门禁：版本所选语言（supportLangs ∪ defaultLang）译文须全部确认
        validateTranslations(version);
        // §5.2 / §5.16 版本设置与逻辑规则配置态校验（提交审批前必须通过）
        versionService.validateSettingsForSubmit(versionId);
        questionService.validateQuestionConfigForSubmit(versionId);
        // 审批流程按问卷归属科室匹配 SurveyApprovalFlow（问卷归属科室为空时回退提交人所在科室）
        Long submitterDeptId = user.getDeptId() != null ? user.getDeptId() : survey.getDeptId();
        String submitterDeptName = user.getDeptId() != null && StringUtils.isNotBlank(user.getDeptName())
            ? user.getDeptName() : survey.getDeptName();
        Long flowDeptId = survey.getDeptId() != null ? survey.getDeptId() : user.getDeptId();
        String flowDeptName = survey.getDeptId() != null && StringUtils.isNotBlank(survey.getDeptName())
            ? survey.getDeptName() : user.getDeptName();
        List<FlowNode> nodes = resolveNodes(flowDeptId, flowDeptName);
        // §3.5.1 orgScope=DEPT 要求审批科室（问卷归属科室）非空
        if (flowDeptId == null && nodes.stream().anyMatch(n -> "DEPT".equals(n.orgScope()))) {
            throw new ServiceException("问卷归属科室为空，无法匹配科室审批人");
        }
        int totalLevels = nodes.stream().mapToInt(FlowNode::level).max().orElse(2);
        Date now = new Date();
        // 创建审批实例并固化审批流快照（当前层级从第 1 层开始）
        SurveyApproval approval = new SurveyApproval();
        approval.setSurveyId(version.getSurveyId());
        approval.setVersionId(versionId);
        approval.setVersionNo(version.getVersionNo());
        approval.setTitle(version.getTitle() != null ? version.getTitle() : survey.getTitle());
        approval.setStatus(APPROVAL_RUNNING);
        approval.setFlowSnapshot(buildSnapshot(nodes));
        approval.setCurrentLevel(1);
        approval.setTotalLevels(totalLevels);
        approval.setOrgId(submitterDeptId);
        approval.setOrgName(submitterDeptName);
        approval.setSubmitterId(user.getUserId());
        approval.setSubmitterName(displayName(user));
        approval.setSubmitNote(submitNote);
        approval.setSubmitSeq(nextSubmitSeq(versionId));
        approval.setSubmitTime(now);
        approval.setCreateTime(now);
        approvalMapper.insert(approval);

        // 逐层激活审批：从第 1 层开始创建任务；若该层任务全部为自动通过（提交人即审批人）则继续激活下一层，直到出现真实待审批层
        List<String> autoPassed = new ArrayList<>();
        // 提交人身份快照：用于匹配当前层审批人，命中时自动通过并落库为已通过任务
        ApprovalActor submitter = new ApprovalActor(user.getUserId(), displayName(user), rolesOf(user), user.getDeptId());
        // roleKey → roleName 映射：生成自动通过提示语时展示角色名称
        Map<String, String> roleNames = loadRoleNames();
        int level = 1;
        while (level <= totalLevels) {
            // 为当前层创建任务；提交人命中当前层审批人时写入已通过任务并收集提示语
            autoPassed.addAll(createTasksForLevel(approval, nodes, level, submitter, now, roleNames));
            // 当前层任务已全部通过/失效：继续激活下一层
            if (allTasksDone(approval.getId(), level)) {
                level++;
            } else {
                // 存在待处理任务：停在本层等待审批
                break;
            }
        }
        // 完整通过分支：所有层级均在提交阶段自动通过，无需进入待审批流转
        if (level > totalLevels) {
            approval.setCurrentLevel(totalLevels);
            // 直接完成审批：审批单置通过、版本生效并发布事件，返回生效状态
            complete(approval, version, survey, now, user.getUserId(), displayName(user), totalLevels);
            return new ApprovalSubmitResultDto(approval.getId(), VersionStatusEnum.ACTIVE.getCode(), autoPassed);
        }
        // 存在待审批层：回写当前激活层级
        approval.setCurrentLevel(level);
        approvalMapper.updateById(approval);
        // 版本置为待审批并记录提审时间
        versionService.markPendingApproval(versionId, now);
        // 问卷尚无生效版本时，同步问卷状态为待审批
        if (survey.getActiveVersionId() == null) {
            surveyService.markPendingApprovalIfNoActiveVersion(survey.getId());
        }
        // 向当前层实际审批人发送待审批通知并生成待办
        notifyPendingLevel(approval, version, survey, level, displayName(user), "SUBMIT_APPROVER");
        // 返回待审批结果：附带已自动通过层级的提示语
        return new ApprovalSubmitResultDto(approval.getId(), VersionStatusEnum.PENDING_APPROVAL.getCode(), autoPassed);
    }

    /**
     * 审批通过当前任务（同层全部通过则流转下一层，末级通过则版本生效）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approve(Long taskId, String comment) {
        LoginUser user = requireLoginUser();
        // 校验任务为待处理、当前用户有权处理，且审批实例仍在审批中
        SurveyApprovalTask task = requirePendingTask(taskId);
        if (!canAct(task, user)) {
            throw new ServiceException("无权审批该任务");
        }
        // 审批动作按任务资格（指定人/角色+机构范围）校验，加载审批实例忽略列表数据权限
        SurveyApproval approval = DataPermissionHelper.ignore(() -> approvalMapper.selectById(task.getApprovalId()));
        if (approval == null || !Integer.valueOf(APPROVAL_RUNNING).equals(approval.getStatus())) {
            throw new ServiceException("审批实例已结束");
        }
        Date now = new Date();
        String actorName = displayName(user);
        Long actorId = user.getUserId();
        int actorLevel = task.getLevelNo();
        // 写入通过任务：记录处理人/处理时间/审批意见
        task.setStatus(TASK_PASSED);
        task.setActTime(now);
        task.setAssigneeId(actorId);
        task.setAssigneeName(actorName);
        task.setComment(comment);
        taskMapper.updateById(task);
        notificationService.finishTodo(task.getId(), actorId, ISurveyNotificationService.TODO_HANDLED);
        // 或签（task_mode=1）：本层任一审批人通过即视为该层完成，同层其余待处理任务置为已失效
        if (Integer.valueOf(1).equals(task.getTaskMode())) {
            invalidateOtherPendingTasks(approval.getId(), task.getLevelNo(), task.getId());
        }
        // 同层仍有未处理任务（会签）：等待其他审批人，暂不流转
        if (!allTasksDone(approval.getId(), task.getLevelNo())) {
            return;
        }
        // 节点审批结束：清理本版本全部待处理待办（同角色多人会生成多条待办）；进入下一节点时再重新生成
        notificationService.finishTodosByVersion(approval.getVersionId(), ISurveyNotificationService.TODO_INVALID);
        SurveyVersionDto version = versionService.getVersion(approval.getVersionId());
        SurveyDto survey = surveyService.findBasic(approval.getSurveyId());
        List<FlowNode> nodes = parseNodes(approval.getFlowSnapshot());
        // 逐层激活时的自动通过判定以「提交人」为准（而非当前审批人），任务落库时间取提交时间
        ApprovalActor submitter = loadSubmitter(approval);
        Date actTime = approval.getSubmitTime() != null ? approval.getSubmitTime() : now;
        Map<String, String> roleNames = loadRoleNames();
        int nextLevel = task.getLevelNo() + 1;
        int totalLevels = approval.getTotalLevels() == null ? task.getLevelNo() : approval.getTotalLevels();
        Long finalActorId = actorId;
        String finalActorName = actorName;
        // 向后逐层激活：为下一层创建任务（提交人命中审批人时自动通过），直至出现待审批层或全部通过
        while (nextLevel <= totalLevels) {
            // 按快照为下一层创建任务
            createTasksForLevel(approval, nodes, nextLevel, submitter, actTime, roleNames);
            if (allTasksDone(approval.getId(), nextLevel)) {
                // 该层因提交人即审批人自动通过，末级实际处理人为提交人
                if (submitter.userId() != null) {
                    finalActorId = submitter.userId();
                    finalActorName = submitter.name();
                }
                nextLevel++;
            } else {
                break;
            }
        }
        // 全部层级通过：完成审批使版本生效，末级实际处理人取最终审批人
        if (nextLevel > totalLevels) {
            approval.setCurrentLevel(totalLevels);
            complete(approval, version, survey, now, finalActorId, finalActorName, totalLevels);
        } else {
            // 仍有待审批层：更新当前层级并发送通过通知/下一层待办
            approval.setCurrentLevel(nextLevel);
            approvalMapper.updateById(approval);
            notifyPass(approval, version, survey, actorLevel, nextLevel, actorId, actorName);
        }
    }

    /**
     * 审批驳回当前任务（版本置为已驳回并失效其余待办）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reject(Long taskId, String comment) {
        LoginUser user = requireLoginUser();
        // 驳回必须填写审批意见
        if (StringUtils.isBlank(comment)) {
            throw new ServiceException("驳回必须填写审批意见");
        }
        // 校验任务为待处理、当前用户有权处理，且审批实例仍在审批中
        SurveyApprovalTask task = requirePendingTask(taskId);
        if (!canAct(task, user)) {
            throw new ServiceException("无权审批该任务");
        }
        // 审批动作按任务资格（指定人/角色+机构范围）校验，加载审批实例忽略列表数据权限
        SurveyApproval approval = DataPermissionHelper.ignore(() -> approvalMapper.selectById(task.getApprovalId()));
        if (approval == null || !Integer.valueOf(APPROVAL_RUNNING).equals(approval.getStatus())) {
            throw new ServiceException("审批实例已结束");
        }
        Date now = new Date();
        String actorName = displayName(user);
        Long actorId = user.getUserId();
        int rejectLevel = task.getLevelNo();
        // 写入驳回任务：记录处理人/处理时间/驳回意见
        task.setStatus(TASK_REJECTED);
        task.setActTime(now);
        task.setAssigneeId(actorId);
        task.setAssigneeName(actorName);
        task.setComment(comment);
        taskMapper.updateById(task);
        notificationService.finishTodo(task.getId(), actorId, ISurveyNotificationService.TODO_HANDLED);
        notificationService.finishTodosByVersion(approval.getVersionId(), ISurveyNotificationService.TODO_INVALID);

        // 审批单置为已驳回并记录结束时间
        approval.setStatus(APPROVAL_REJECTED);
        approval.setFinishTime(now);
        approvalMapper.updateById(approval);
        // 失效审批单下其余待处理任务
        invalidatePendingTasks(approval.getId());
        // 通知提交人（含驳回意见）及同层其他审批人
        notifyReject(approval, rejectLevel, actorId, actorName, comment);
        // 待审批版本置为已驳回；无生效版本时问卷回退草稿
        versionService.markRejectedIfPending(approval.getVersionId());
        SurveyDto survey = surveyService.findBasic(approval.getSurveyId());
        if (survey != null && survey.getActiveVersionId() == null) {
            surveyService.markDraftIfNoActiveVersion(approval.getSurveyId());
        }
    }

    /**
     * 撤回审批单（版本恢复草稿并失效待办任务）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void withdraw(Long approvalId) {
        LoginUser user = requireLoginUser();
        // 撤回动作按提交人身份校验，加载审批实例忽略列表数据权限
        SurveyApproval approval = DataPermissionHelper.ignore(() -> approvalMapper.selectById(approvalId));
        if (approval == null) {
            throw new ServiceException("审批实例不存在");
        }
        // 仅提交人可撤回进行中的审批单
        if (!user.getUserId().equals(approval.getSubmitterId())) {
            throw new ServiceException("仅提交人可撤回");
        }
        if (!Integer.valueOf(APPROVAL_RUNNING).equals(approval.getStatus())) {
            throw new ServiceException("当前审批不可撤回");
        }
        Date now = new Date();
        // 审批单置为已撤回并记录结束时间
        approval.setStatus(APPROVAL_WITHDRAWN);
        approval.setFinishTime(now);
        approvalMapper.updateById(approval);
        // 失效剩余待处理任务与待办
        invalidatePendingTasks(approval.getId());
        notificationService.finishTodosByVersion(approval.getVersionId(), ISurveyNotificationService.TODO_INVALID);
        // 待审批版本恢复草稿；无生效版本时问卷回退草稿
        versionService.revertPendingToDraft(approval.getVersionId());
        SurveyDto survey = surveyService.findBasic(approval.getSurveyId());
        if (survey != null && survey.getActiveVersionId() == null) {
            surveyService.markDraftIfNoActiveVersion(approval.getSurveyId());
        }
    }

    /**
     * 查询版本的全部审批记录（按提交轮次升序；带审批表数据权限）
     */
    @Override
    public List<ApprovalDto> listByVersion(Long versionId) {
        // 按提交轮次升序返回版本全部审批记录（数据权限按提交人科室/提交人过滤）
        List<SurveyApproval> approvals = approvalMapper.selectListDataScope(Wrappers.<SurveyApproval>lambdaQuery()
            .eq(SurveyApproval::getVersionId, versionId)
            .orderByAsc(SurveyApproval::getSubmitSeq));
        List<ApprovalDto> result = new ArrayList<>();
        for (SurveyApproval approval : approvals) {
            result.add(toDto(approval));
        }
        return result;
    }

    /**
     * 查询当前登录用户的待办审批任务
     */
    @Override
    public List<ApprovalTaskDto> myPendingTasks() {
        LoginUser user = requireLoginUser();
        LambdaQueryWrapper<SurveyApprovalTask> lqw = Wrappers.lambdaQuery();
        applyPendingUserMatch(lqw, user);
        lqw.orderByDesc(SurveyApprovalTask::getCreateTime);
        List<ApprovalTaskDto> result = new ArrayList<>();
        for (SurveyApprovalTask task : taskMapper.selectList(lqw)) {
            result.add(toTaskDto(task));
        }
        return result;
    }

    /**
     * 审批任务/记录分页查询（按试卷版本返回：一个版本一行）
     * <p>同一版本多轮审批/多个审批节点时，仅取该版本最新一轮审批实例；当前用户仅展示其在该版本最新节点记录，
     * todo 仅返回本人可处理的待处理节点，done 仅返回本人已处理的节点，all 返回数据权限范围内全部版本。</p>
     */
    @Override
    public Page<ApprovalTaskRecordDto> taskPage(ApprovalTaskQueryDto query, PageQuery pageQuery) {
        ApprovalTaskQueryDto q = query == null ? new ApprovalTaskQueryDto() : query;
        String scope = StringUtils.isBlank(q.getScope()) ? "todo" : q.getScope().trim().toLowerCase();
        if (!"todo".equals(scope) && !"done".equals(scope) && !"all".equals(scope)) {
            throw new ServiceException("查询范围非法: " + q.getScope());
        }
        LoginUser user = requireLoginUser();
        if ("all".equals(scope)) {
            return taskPageAll(q, user, pageQuery);
        }
        return taskPageByTask(scope, q, user, pageQuery);
    }

    /**
     * 全部审批记录分页：按版本取最新一轮审批实例（受审批表数据权限控制）
     */
    private Page<ApprovalTaskRecordDto> taskPageAll(ApprovalTaskQueryDto q, LoginUser user, PageQuery pageQuery) {
        LambdaQueryWrapper<SurveyApproval> approvalQuery = buildApprovalQueryWrapper(q);
        // 一个版本只保留最新一轮审批实例
        approvalQuery.apply(LATEST_APPROVAL_SQL);
        approvalQuery.orderByDesc(SurveyApproval::getSubmitTime).orderByDesc(SurveyApproval::getId);
        Page<SurveyApproval> pageParam = pageQuery == null ? new Page<>(1, 10) : pageQuery.build();
        // 审批表数据权限：按提交人科室/提交人过滤
        Page<SurveyApproval> page = approvalMapper.selectPageDataScope(pageParam, approvalQuery);
        // 展示当前用户在该版本最新一轮中的最新节点；无本人节点时回退展示该轮最新节点
        Map<Long, SurveyApprovalTask> taskMap = loadLatestTasks(page.getRecords(), user, true);
        return buildTaskRecordPage(page, taskMap);
    }

    /**
     * 待办/已办分页：以任务归属筛选版本，再按版本取最新一轮审批实例（一个版本一行）
     */
    private Page<ApprovalTaskRecordDto> taskPageByTask(String scope, ApprovalTaskQueryDto q, LoginUser user, PageQuery pageQuery) {
        LambdaQueryWrapper<SurveyApprovalTask> taskQuery = Wrappers.lambdaQuery();
        if ("todo".equals(scope)) {
            // 待办：当前用户可处理的待处理任务（指定人或角色池+机构范围）
            applyPendingUserMatch(taskQuery, user);
            taskQuery.orderByDesc(SurveyApprovalTask::getLevelNo)
                .orderByDesc(SurveyApprovalTask::getCreateTime)
                .orderByDesc(SurveyApprovalTask::getId);
        } else {
            // 已办：本人已通过/已驳回的任务，支持按处理时间过滤
            taskQuery.eq(SurveyApprovalTask::getAssigneeId, user.getUserId())
                .in(SurveyApprovalTask::getStatus, Arrays.asList(TASK_PASSED, TASK_REJECTED))
                .ge(q.getActTimeStart() != null, SurveyApprovalTask::getActTime, q.getActTimeStart())
                .le(q.getActTimeEnd() != null, SurveyApprovalTask::getActTime, q.getActTimeEnd())
                .orderByDesc(SurveyApprovalTask::getActTime)
                .orderByDesc(SurveyApprovalTask::getLevelNo)
                .orderByDesc(SurveyApprovalTask::getId);
        }
        List<SurveyApprovalTask> tasks = taskMapper.selectList(taskQuery);
        if (tasks.isEmpty()) {
            return emptyTaskRecordPage(pageQuery);
        }
        // 每条审批实例取当前用户最新的一条节点任务（按层级、时间倒序）
        Map<Long, SurveyApprovalTask> taskByApproval = new LinkedHashMap<>();
        for (SurveyApprovalTask task : tasks) {
            if (task.getApprovalId() != null) {
                taskByApproval.putIfAbsent(task.getApprovalId(), task);
            }
        }
        if ("done".equals(scope)) {
            // 同一审批实例下仍有本人待处理任务时，说明该版本最新节点是待办，不再在已办展示
            LambdaQueryWrapper<SurveyApprovalTask> pendingQuery = Wrappers.lambdaQuery();
            applyPendingUserMatch(pendingQuery, user);
            for (SurveyApprovalTask pending : taskMapper.selectList(pendingQuery.select(SurveyApprovalTask::getApprovalId))) {
                if (pending.getApprovalId() != null) {
                    taskByApproval.remove(pending.getApprovalId());
                }
            }
            if (taskByApproval.isEmpty()) {
                return emptyTaskRecordPage(pageQuery);
            }
        }
        LambdaQueryWrapper<SurveyApproval> approvalQuery = buildApprovalQueryWrapper(q);
        approvalQuery.in(SurveyApproval::getId, taskByApproval.keySet());
        // 待办/已办按任务归属精确筛选（忽略审批表数据权限，避免跨科室指定审批人看不到本人任务）
        approvalQuery.apply(LATEST_APPROVAL_SQL);
        if ("todo".equals(scope)) {
            approvalQuery.eq(SurveyApproval::getStatus, APPROVAL_RUNNING);
        }
        approvalQuery.orderByDesc(SurveyApproval::getSubmitTime).orderByDesc(SurveyApproval::getId);
        Page<SurveyApproval> pageParam = pageQuery == null ? new Page<>(1, 10) : pageQuery.build();
        Page<SurveyApproval> page = DataPermissionHelper.ignore(() -> approvalMapper.selectPage(pageParam, approvalQuery));
        return buildTaskRecordPage(page, taskByApproval);
    }

    /**
     * 批量加载审批实例的任务，并选出当前用户在该版本最新一轮中的最新节点任务
     *
     * @param fallbackLatest 当前用户无节点任务时是否回退取该审批实例的最新节点任务（all 范围使用）
     */
    private Map<Long, SurveyApprovalTask> loadLatestTasks(List<SurveyApproval> approvals, LoginUser user,
                                                          boolean fallbackLatest) {
        Map<Long, SurveyApprovalTask> result = new HashMap<>();
        if (approvals == null || approvals.isEmpty()) {
            return result;
        }
        List<Long> approvalIds = new ArrayList<>();
        for (SurveyApproval approval : approvals) {
            if (approval != null && approval.getId() != null) {
                approvalIds.add(approval.getId());
            }
        }
        if (approvalIds.isEmpty()) {
            return result;
        }
        // 按层级倒序、时间倒序加载任务，确保同一版本优先取到最新节点
        List<SurveyApprovalTask> tasks = taskMapper.selectList(Wrappers.<SurveyApprovalTask>lambdaQuery()
            .in(SurveyApprovalTask::getApprovalId, approvalIds)
            .orderByDesc(SurveyApprovalTask::getLevelNo)
            .orderByDesc(SurveyApprovalTask::getCreateTime)
            .orderByDesc(SurveyApprovalTask::getId));
        Map<Long, List<SurveyApprovalTask>> grouped = new LinkedHashMap<>();
        for (SurveyApprovalTask task : tasks) {
            if (task != null && task.getApprovalId() != null) {
                grouped.computeIfAbsent(task.getApprovalId(), k -> new ArrayList<>()).add(task);
            }
        }
        for (Long approvalId : approvalIds) {
            List<SurveyApprovalTask> list = grouped.getOrDefault(approvalId, List.of());
            SurveyApprovalTask chosen = null;
            for (SurveyApprovalTask task : list) {
                if (isUserNodeTask(task, user)) {
                    chosen = task;
                    break;
                }
            }
            if (chosen == null && fallbackLatest && !list.isEmpty()) {
                chosen = list.get(0);
            }
            result.put(approvalId, chosen);
        }
        return result;
    }

    /**
     * 判断审批任务是否属于当前用户的节点记录（指定人任务看处理人；角色池待处理任务看角色+机构范围）
     */
    private boolean isUserNodeTask(SurveyApprovalTask task, LoginUser user) {
        if (task == null || user == null || user.getUserId() == null) {
            return false;
        }
        if (task.getAssigneeId() != null) {
            return task.getAssigneeId().equals(user.getUserId());
        }
        if (!Integer.valueOf(TASK_PENDING).equals(task.getStatus())) {
            return false;
        }
        if (task.getRequiredRoleKey() == null || !rolesOf(user).contains(task.getRequiredRoleKey())) {
            return false;
        }
        if ("DEPT".equals(task.getOrgScope())) {
            return task.getOrgId() != null && task.getOrgId().equals(user.getDeptId());
        }
        return true;
    }

    /**
     * 组装审批记录分页结果（审批实例 + 选中任务节点）
     */
    private Page<ApprovalTaskRecordDto> buildTaskRecordPage(Page<SurveyApproval> page,
                                                            Map<Long, SurveyApprovalTask> taskMap) {
        Page<ApprovalTaskRecordDto> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        List<ApprovalTaskRecordDto> records = new ArrayList<>(page.getRecords().size());
        for (SurveyApproval approval : page.getRecords()) {
            SurveyApprovalTask task = approval.getId() == null ? null : taskMap.get(approval.getId());
            records.add(toTaskRecord(approval, task));
        }
        result.setRecords(records);
        return result;
    }

    /**
     * 构造空分页结果
     */
    private Page<ApprovalTaskRecordDto> emptyTaskRecordPage(PageQuery pageQuery) {
        Page<Object> empty = pageQuery == null ? new Page<>(1, 10, 0) : pageQuery.build();
        Page<ApprovalTaskRecordDto> result = new Page<>(empty.getCurrent(), empty.getSize(), 0);
        result.setRecords(new ArrayList<>());
        return result;
    }

    /**
     * 审批数据统计：待我处理数 / 我已处理数 / 全部审批中数 / 全部审批通过数（支持按创建时间范围过滤）
     */
    @Override
    public ApprovalStatDto statistics(ApprovalStatQueryDto query) {
        ApprovalStatQueryDto q = query == null ? new ApprovalStatQueryDto() : query;
        LoginUser user = requireLoginUser();
        ApprovalStatDto dto = new ApprovalStatDto();
        // 待我处理：按当前用户匹配待办任务
        LambdaQueryWrapper<SurveyApprovalTask> pendingQuery = Wrappers.lambdaQuery();
        applyPendingUserMatch(pendingQuery, user);
        pendingQuery.ge(q.getCreateTimeStart() != null, SurveyApprovalTask::getCreateTime, q.getCreateTimeStart());
        pendingQuery.le(q.getCreateTimeEnd() != null, SurveyApprovalTask::getCreateTime, q.getCreateTimeEnd());
        dto.setMyPendingCount(taskMapper.selectCount(pendingQuery));
        // 我已处理：本人处理且结果为通过/驳回
        dto.setMyHandledCount(taskMapper.selectCount(Wrappers.<SurveyApprovalTask>lambdaQuery()
            .eq(SurveyApprovalTask::getAssigneeId, user.getUserId())
            .in(SurveyApprovalTask::getStatus, Arrays.asList(TASK_PASSED, TASK_REJECTED))
            .ge(q.getCreateTimeStart() != null, SurveyApprovalTask::getCreateTime, q.getCreateTimeStart())
            .le(q.getCreateTimeEnd() != null, SurveyApprovalTask::getCreateTime, q.getCreateTimeEnd())));
        // 全部审批中/已通过：按审批实例状态统计（带审批表数据权限）
        dto.setTotalApprovingCount(approvalMapper.selectCountDataScope(Wrappers.<SurveyApproval>lambdaQuery()
            .eq(SurveyApproval::getStatus, APPROVAL_RUNNING)
            .ge(q.getCreateTimeStart() != null, SurveyApproval::getCreateTime, q.getCreateTimeStart())
            .le(q.getCreateTimeEnd() != null, SurveyApproval::getCreateTime, q.getCreateTimeEnd())));
        dto.setTotalApprovedCount(approvalMapper.selectCountDataScope(Wrappers.<SurveyApproval>lambdaQuery()
            .eq(SurveyApproval::getStatus, APPROVAL_PASSED)
            .ge(q.getCreateTimeStart() != null, SurveyApproval::getCreateTime, q.getCreateTimeStart())
            .le(q.getCreateTimeEnd() != null, SurveyApproval::getCreateTime, q.getCreateTimeEnd())));
        return dto;
    }

    /**
     * 当前用户可处理的待办任务条件（指定人任务或角色池+机构范围匹配）
     */
    private void applyPendingUserMatch(LambdaQueryWrapper<SurveyApprovalTask> lqw, LoginUser user) {
        lqw.eq(SurveyApprovalTask::getStatus, TASK_PENDING);
        Set<String> roles = rolesOf(user);
        if (roles.isEmpty()) {
            lqw.eq(SurveyApprovalTask::getAssigneeId, user.getUserId());
            return;
        }
        // 指定人任务：assignee_id=本人；角色池任务：assignee_id 为空且角色命中，并按机构范围过滤（DEPT 仅限本部门）
        Long deptId = user.getDeptId();
        lqw.and(w -> w.eq(SurveyApprovalTask::getAssigneeId, user.getUserId())
            .or(o -> o.isNull(SurveyApprovalTask::getAssigneeId)
                .in(SurveyApprovalTask::getRequiredRoleKey, roles)
                .and(s -> s.eq(SurveyApprovalTask::getOrgScope, "GLOBAL")
                    .or(d -> d.eq(SurveyApprovalTask::getOrgScope, "DEPT")
                        .eq(deptId != null, SurveyApprovalTask::getOrgId, deptId)
                        .apply(deptId == null, "1 = 0")))));
    }

    /**
     * 构建审批实例查询条件（关键字/部门/提交人/审批时间/审批状态）
     */
    private LambdaQueryWrapper<SurveyApproval> buildApprovalQueryWrapper(ApprovalTaskQueryDto q) {
        LambdaQueryWrapper<SurveyApproval> lqw = Wrappers.lambdaQuery();
        if (StringUtils.isNotBlank(q.getKeyword())) {
            String kw = q.getKeyword().trim();
            lqw.and(w -> w.like(SurveyApproval::getTitle, kw)
                .or().apply("CAST(id AS CHAR) LIKE CONCAT('%', {0}, '%')", kw)
                .or().like(SurveyApproval::getSubmitterName, kw));
        }
        lqw.eq(q.getDeptId() != null, SurveyApproval::getOrgId, q.getDeptId());
        lqw.like(StringUtils.isNotBlank(q.getDeptName()), SurveyApproval::getOrgName, q.getDeptName());
        lqw.eq(q.getSubmitterId() != null, SurveyApproval::getSubmitterId, q.getSubmitterId());
        lqw.like(StringUtils.isNotBlank(q.getSubmitterName()), SurveyApproval::getSubmitterName, q.getSubmitterName());
        lqw.ge(q.getSubmitTimeStart() != null, SurveyApproval::getSubmitTime, q.getSubmitTimeStart());
        lqw.le(q.getSubmitTimeEnd() != null, SurveyApproval::getSubmitTime, q.getSubmitTimeEnd());
        lqw.eq(q.getStatus() != null, SurveyApproval::getStatus, q.getStatus());
        return lqw;
    }

    /**
     * 审批实例与任务组装为列表记录 DTO
     */
    private ApprovalTaskRecordDto toTaskRecord(SurveyApproval approval, SurveyApprovalTask task) {
        ApprovalTaskRecordDto dto = new ApprovalTaskRecordDto();
        if (approval != null) {
            dto.setApprovalId(approval.getId());
            dto.setSurveyId(approval.getSurveyId());
            dto.setVersionId(approval.getVersionId());
            dto.setVersionNo(approval.getVersionNo());
            dto.setTitle(approval.getTitle());
            dto.setSubmitterId(approval.getSubmitterId());
            dto.setSubmitterName(approval.getSubmitterName());
            dto.setDeptId(approval.getOrgId());
            dto.setDeptName(approval.getOrgName());
            dto.setSubmitNote(approval.getSubmitNote());
            dto.setSubmitSeq(approval.getSubmitSeq());
            dto.setSubmitTime(approval.getSubmitTime());
            dto.setFinishTime(approval.getFinishTime());
            dto.setStatus(approval.getStatus());
            // 当前审批状态等同问卷版本审批状态：按最新审批实例状态 + 当前层级推导，而非具体任务状态
            ApprovalCurrentStatusEnum currentStatus = ApprovalCurrentStatusEnum.resolve(
                approval.getStatus(), approval.getCurrentLevel());
            dto.setCurrentApprovalStatus(currentStatus == null ? null : currentStatus.getCode());
            dto.setCurrentApprovalStatusLabel(currentStatus == null ? "" : currentStatus.getLabel());
            dto.setCurrentLevel(approval.getCurrentLevel());
            dto.setTotalLevels(approval.getTotalLevels());
        }
        if (task != null) {
            dto.setTaskId(task.getId());
            dto.setLevelNo(task.getLevelNo());
            dto.setTaskMode(task.getTaskMode());
            dto.setRequiredRoleKey(task.getRequiredRoleKey());
            dto.setTaskStatus(task.getStatus());
            dto.setAssigneeId(task.getAssigneeId());
            dto.setAssigneeName(task.getAssigneeName());
            dto.setActTime(task.getActTime());
            dto.setComment(task.getComment());
            dto.setTaskCreateTime(task.getCreateTime());
        }
        return dto;
    }

    // ---------- 内部辅助 ----------

    /**
     * 获取当前登录用户，未登录时抛出异常
     */
    private LoginUser requireLoginUser() {
        LoginUser user = LoginHelper.getLoginUser();
        if (user == null || user.getUserId() == null) {
            throw new ServiceException("未登录");
        }
        return user;
    }

    /**
     * 获取用户显示名（优先昵称，缺失时回退用户名）
     */
    private String displayName(LoginUser user) {
        if (StringUtils.isNotBlank(user.getNickname())) {
            return user.getNickname();
        }
        return user.getUsername();
    }

    /**
     * 获取用户角色编码集合
     */
    private Set<String> rolesOf(LoginUser user) {
        return user.getRolePermission() == null ? Set.of() : user.getRolePermission();
    }

    /**
     * 计算版本下一次提交的审批轮次序号
     */
    private int nextSubmitSeq(Long versionId) {
        SurveyApproval last = DataPermissionHelper.ignore(() -> approvalMapper.selectOne(Wrappers.<SurveyApproval>lambdaQuery()
            .eq(SurveyApproval::getVersionId, versionId)
            .orderByDesc(SurveyApproval::getSubmitSeq)
            .last("limit 1")));
        return last == null || last.getSubmitSeq() == null ? 1 : last.getSubmitSeq() + 1;
    }

    /**
     * 解析适用的审批节点（优先科室配置，其次全局默认配置）
     */
    private List<FlowNode> resolveNodes(Long deptId, String deptName) {
        ApprovalFlowDto flow = flowService.resolveActiveFlow(deptId);
        // 无流程配置时回退默认两级角色：科室领导 / 院级管理员
        int t1 = 1;
        String v1 = LEVEL1_ROLE;
        int t2 = 1;
        String v2 = LEVEL2_ROLE;
        if (flow != null) {
            if (flow.getLevel1ApproverType() != null) {
                t1 = flow.getLevel1ApproverType();
            }
            if (StringUtils.isNotBlank(flow.getLevel1ApproverValue())) {
                v1 = flow.getLevel1ApproverValue();
            }
            if (flow.getLevel2ApproverType() != null) {
                t2 = flow.getLevel2ApproverType();
            }
            if (StringUtils.isNotBlank(flow.getLevel2ApproverValue())) {
                v2 = flow.getLevel2ApproverValue();
            }
        }
        List<FlowNode> nodes = new ArrayList<>();
        // 审批人类型 1=角色池（roleKey），2=指定用户（解析 userIds）；一级限问卷归属科室，二级全局
        nodes.add(new FlowNode(1, t1 == 1 ? v1.trim() : null, t1 == 2 ? parseUserIds(v1) : List.of(), "DEPT", deptId, deptName));
        nodes.add(new FlowNode(2, t2 == 1 ? v2.trim() : null, t2 == 2 ? parseUserIds(v2) : List.of(), "GLOBAL", null, null));
        return nodes;
    }

    /**
     * 解析审批人用户ID列表（兼容 JSON 数组与逗号分隔）
     */
    private List<Long> parseUserIds(String value) {
        List<Long> ids = new ArrayList<>();
        if (StringUtils.isBlank(value)) {
            return ids;
        }
        try {
            JsonNode node = JsonUtils.getObjectMapper().readTree(value);
            if (node != null && node.isArray()) {
                node.forEach(item -> ids.add(item.asLong()));
                return ids;
            }
        } catch (Exception ignored) {
            // 兼容逗号分隔
        }
        for (String part : value.split(",")) {
            if (!part.isBlank()) {
                try {
                    ids.add(Long.valueOf(part.trim()));
                } catch (NumberFormatException ignored) {
                    // 忽略非法 id
                }
            }
        }
        return ids;
    }

    /**
     * 将审批节点构造成审批流快照 JSON
     */
    private String buildSnapshot(List<FlowNode> nodes) {
        // 快照固化节点层级、角色/指定人、机构范围，供后续逐层激活时还原
        ObjectMapper mapper = JsonUtils.getObjectMapper();
        ObjectNode root = mapper.createObjectNode();
        ArrayNode array = root.putArray("nodes");
        for (FlowNode node : nodes) {
            ObjectNode n = array.addObject();
            n.put("level", node.level());
            n.put("mode", "ANY");
            if (node.roleKey() != null) {
                n.put("roleKey", node.roleKey());
            }
            n.put("orgScope", node.orgScope());
            ArrayNode ids = n.putArray("approverUserIds");
            node.userIds().forEach(ids::add);
        }
        return root.toString();
    }

    /**
     * 从审批流快照 JSON 还原审批节点
     */
    private List<FlowNode> parseNodes(String snapshot) {
        List<FlowNode> nodes = new ArrayList<>();
        if (StringUtils.isBlank(snapshot)) {
            return nodes;
        }
        try {
            JsonNode root = JsonUtils.getObjectMapper().readTree(snapshot);
            JsonNode array = root == null ? null : root.get("nodes");
            if (array != null && array.isArray()) {
                for (JsonNode n : array) {
                    List<Long> ids = new ArrayList<>();
                    JsonNode idNode = n.get("approverUserIds");
                    if (idNode != null && idNode.isArray()) {
                        idNode.forEach(item -> ids.add(item.asLong()));
                    }
                    nodes.add(new FlowNode(n.path("level").asInt(), n.path("roleKey").asText(null),
                        ids, n.path("orgScope").asText("GLOBAL"), null, null));
                }
            }
        } catch (Exception e) {
            // 快照解析失败视为数据异常，阻断流程
            throw new ServiceException("审批流快照解析失败");
        }
        return nodes;
    }

    /**
     * 为指定审批层级创建任务（提交人命中审批人时自动通过并生成提示语）
     */
    private List<String> createTasksForLevel(SurveyApproval approval, List<FlowNode> nodes,
                                             int level, ApprovalActor submitter, Date actTime,
                                             Map<String, String> roleNames) {
        List<String> autoPassed = new ArrayList<>();
        // 遍历快照节点，仅处理当前层级节点
        for (FlowNode node : nodes) {
            if (node.level() != level) {
                continue;
            }
            // 节点机构取快照中的节点机构（一级=问卷归属科室），缺失时回退审批单机构快照
            Long orgId = node.orgId() != null ? node.orgId() : approval.getOrgId();
            String orgName = node.orgId() != null ? node.orgName() : approval.getOrgName();
            if (matches(node, submitter, orgId)) {
                // §3.5.1 提交人即当前层审批人：写一条已通过任务（assignee=提交人、act_time=提交时间、comment=提示语）
                String msg = autoPassMessage(node, roleNames);
                insertTask(approval, node, TASK_PASSED, submitter.userId(), submitter.name(), msg, actTime, orgId, orgName);
                autoPassed.add(msg);
            } else if (!node.userIds().isEmpty()) {
                // 指定用户审批：每个用户一条待办任务（或签）
                for (Long uid : node.userIds()) {
                    insertTask(approval, node, TASK_PENDING, uid, null, null, actTime, orgId, orgName);
                }
            } else {
                // 角色池审批：assignee 为空，由具备角色（且符合机构范围）的审批人认领
                insertTask(approval, node, TASK_PENDING, null, null, null, actTime, orgId, orgName);
            }
        }
        return autoPassed;
    }

    /**
     * 写入单条审批任务
     */
    private void insertTask(SurveyApproval approval, FlowNode node, int status, Long assigneeId,
                            String assigneeName, String comment, Date now, Long orgId, String orgName) {
        SurveyApprovalTask task = new SurveyApprovalTask();
        task.setApprovalId(approval.getId());
        task.setLevelNo(node.level());
        task.setTaskMode(1);
        task.setRequiredRoleKey(node.roleKey());
        task.setOrgScope(node.orgScope());
        task.setOrgId(orgId);
        task.setOrgName(orgName);
        task.setAssigneeId(assigneeId);
        task.setAssigneeName(assigneeName);
        task.setStatus(status);
        if (status == TASK_PASSED) {
            task.setActTime(now);
            task.setComment(comment);
        }
        task.setCreateTime(now);
        taskMapper.insert(task);
    }

    /**
     * 判断人员是否匹配审批节点（指定用户，或角色且符合机构范围）
     */
    private boolean matches(FlowNode node, ApprovalActor actor, Long orgId) {
        if (actor == null || actor.userId() == null) {
            return false;
        }
        if (node.userIds().contains(actor.userId())) {
            return true;
        }
        if (node.roleKey() == null || !actor.roles().contains(node.roleKey())) {
            return false;
        }
        // orgScope=DEPT 要求审批人属于问卷归属科室
        if ("DEPT".equals(node.orgScope())) {
            return orgId != null && orgId.equals(actor.deptId());
        }
        return true;
    }

    /**
     * 生成提交人自动通过的提示语
     */
    private String autoPassMessage(FlowNode node, Map<String, String> roleNames) {
        if (node.level() == 1) {
            return "提交人与科室领导为同一人，科室审批默认通过。";
        }
        // 二级（及以后）角色名取 sys_role.role_name，缺失时回退默认名称
        String roleName = node.roleKey() == null ? null : roleNames.get(node.roleKey());
        if (StringUtils.isBlank(roleName)) {
            roleName = node.level() == 2 ? "院级管理员" : "审批人";
        }
        return "提交人与" + roleName + "为同一人，" + roleName + "审批默认通过";
    }

    /** 加载 roleKey → roleName 映射（生成自动通过提示语；角色查询忽略数据权限，避免非全局范围用户查不到业务角色） */
    private Map<String, String> loadRoleNames() {
        Map<String, String> map = new HashMap<>();
        for (SysRoleVo role : DataPermissionHelper.ignore(roleService::selectRoleAll)) {
            if (role != null && StringUtils.isNotBlank(role.getRoleKey()) && StringUtils.isNotBlank(role.getRoleName())) {
                map.putIfAbsent(role.getRoleKey().trim(), role.getRoleName().trim());
            }
        }
        return map;
    }

    /** 加载审批提交人身份（角色、部门、显示名），供逐层激活时判定自动通过 */
    private ApprovalActor loadSubmitter(SurveyApproval approval) {
        Long submitterId = approval.getSubmitterId();
        if (submitterId == null) {
            return new ApprovalActor(null, approval.getSubmitterName(), Set.of(), null);
        }
        Set<String> roles = DataPermissionHelper.ignore(() -> roleService.selectRolePermissionByUserId(submitterId));
        SysUserVo sysUser = DataPermissionHelper.ignore(() -> userService.selectUserById(submitterId));
        String name = sysUser != null && StringUtils.isNotBlank(sysUser.getNickName())
            ? sysUser.getNickName() : approval.getSubmitterName();
        Long deptId = sysUser == null ? null : sysUser.getDeptId();
        return new ApprovalActor(submitterId, name, roles == null ? Set.of() : roles, deptId);
    }

    /** §5.12 译文完整性门禁：校验版本所选语言全部题目译文已确认 */
    private void validateTranslations(SurveyVersionDto version) {
        Set<Integer> langs = new LinkedHashSet<>();
        if (version.getSupportLangs() != null) {
            langs.addAll(version.getSupportLangs());
        }
        langs.add(version.getDefaultLang() == null ? 0 : version.getDefaultLang());
        textService.assertTranslationsComplete(version.getId(), langs);
    }

    /**
     * 判断指定层级的审批任务是否已全部通过或失效
     */
    private boolean allTasksDone(Long approvalId, Integer levelNo) {
        Long pending = taskMapper.selectCount(Wrappers.<SurveyApprovalTask>lambdaQuery()
            .eq(SurveyApprovalTask::getApprovalId, approvalId)
            .eq(SurveyApprovalTask::getLevelNo, levelNo)
            .notIn(SurveyApprovalTask::getStatus, Arrays.asList(TASK_PASSED, TASK_INVALID)));
        return pending == null || pending == 0;
    }

    /**
     * 获取待处理的审批任务，不存在或已处理时抛出异常
     */
    private SurveyApprovalTask requirePendingTask(Long taskId) {
        SurveyApprovalTask task = taskMapper.selectById(taskId);
        if (task == null) {
            throw new ServiceException("审批任务不存在");
        }
        if (!Integer.valueOf(TASK_PENDING).equals(task.getStatus())) {
            throw new ServiceException("该审批任务已处理");
        }
        return task;
    }

    /**
     * 判断当前用户是否有权处理该审批任务
     */
    private boolean canAct(SurveyApprovalTask task, LoginUser user) {
        if (task.getAssigneeId() != null) {
            return task.getAssigneeId().equals(user.getUserId());
        }
        if (task.getRequiredRoleKey() == null || !rolesOf(user).contains(task.getRequiredRoleKey())) {
            return false;
        }
        // 角色池任务按机构范围匹配：DEPT 范围要求审批人与任务机构一致
        if ("DEPT".equals(task.getOrgScope())) {
            return task.getOrgId() != null && task.getOrgId().equals(user.getDeptId());
        }
        return true;
    }

    /**
     * 将审批单下剩余待处理任务置为已失效
     */
    private void invalidatePendingTasks(Long approvalId) {
        List<SurveyApprovalTask> pending = taskMapper.selectList(Wrappers.<SurveyApprovalTask>lambdaQuery()
            .eq(SurveyApprovalTask::getApprovalId, approvalId)
            .eq(SurveyApprovalTask::getStatus, TASK_PENDING));
        for (SurveyApprovalTask task : pending) {
            task.setStatus(TASK_INVALID);
            taskMapper.updateById(task);
        }
    }

    /**
     * 将同层其他待处理任务置为已失效（或签：任一审批人通过后同层其余候选任务失效）
     */
    private void invalidateOtherPendingTasks(Long approvalId, Integer levelNo, Long excludeTaskId) {
        List<SurveyApprovalTask> pending = taskMapper.selectList(Wrappers.<SurveyApprovalTask>lambdaQuery()
            .eq(SurveyApprovalTask::getApprovalId, approvalId)
            .eq(SurveyApprovalTask::getLevelNo, levelNo)
            .eq(SurveyApprovalTask::getStatus, TASK_PENDING)
            .ne(excludeTaskId != null, SurveyApprovalTask::getId, excludeTaskId));
        for (SurveyApprovalTask task : pending) {
            task.setStatus(TASK_INVALID);
            taskMapper.updateById(task);
        }
    }

    /**
     * 完成审批：审批单通过、旧版本置为已替代、当前版本生效并发布事件
     */
    private void complete(SurveyApproval approval, SurveyVersionDto version, SurveyDto survey, Date now,
                          Long approverId, String approverName, Integer finalLevel) {
        // 审批单置为已通过并记录结束时间
        approval.setStatus(APPROVAL_PASSED);
        approval.setFinishTime(now);
        approvalMapper.updateById(approval);
        // 问卷原生效版本（非本版本）置为已替代
        if (survey != null && survey.getActiveVersionId() != null
            && !survey.getActiveVersionId().equals(version.getId())) {
            versionService.markSuperseded(survey.getActiveVersionId());
        }
        // 当前版本生效并记录生效时间
        versionService.activateVersion(version.getId(), now);
        // 回写问卷生效版本指针并置为已发布
        if (survey != null) {
            surveyService.publishVersion(survey.getId(), version.getId(), version.getVersionNo(), version.getTitle());
        }
        // 向提交人及末级其他审批人发送最终通过通知
        notifyFinalPass(approval, version, survey, approverId, approverName,
            finalLevel == null ? (approval.getTotalLevels() == null ? 2 : approval.getTotalLevels()) : finalLevel);
        // §3.0.6.1 事务提交后发布 SurveyPublishedEvent（监听方：投放域自动下发 + 事件 Outbox）
        eventPublisher.publishEvent(new SurveyPublishedEvent(
            version.getSurveyId(), version.getId(),
            version.getAutoDispatch() == null ? 0 : version.getAutoDispatch(),
            version.getDispatchDefaultJson() == null ? null : String.valueOf(version.getDispatchDefaultJson().hashCode()),
            now));
    }

    /**
     * 审批层级名称
     */
    private String levelLabel(int level) {
        if (level == 1) {
            return "科室";
        }
        if (level == 2) {
            return "院级";
        }
        return "第" + level + "级";
    }

    /**
     * 取问卷名称（版本标题优先，缺失取问卷标题）
     */
    private String surveyTitle(SurveyVersionDto version, SurveyDto survey) {
        if (version != null && StringUtils.isNotBlank(version.getTitle())) {
            return version.getTitle();
        }
        if (survey != null && StringUtils.isNotBlank(survey.getTitle())) {
            return survey.getTitle();
        }
        return "问卷";
    }

    /**
     * 获取用户显示名（SysUserVo 版本）
     */
    private String displayName(SysUserVo user) {
        if (user == null) {
            return null;
        }
        if (StringUtils.isNotBlank(user.getNickName())) {
            return user.getNickName();
        }
        if (StringUtils.isNotBlank(user.getUserName())) {
            return user.getUserName();
        }
        return user.getUserId() == null ? null : String.valueOf(user.getUserId());
    }

    /**
     * 按角色标识查询角色ID（忽略数据权限，保证审批人解析对所有提交人/审批人一致）
     */
    private Long findRoleIdByKey(String roleKey) {
        if (StringUtils.isBlank(roleKey)) {
            return null;
        }
        for (SysRoleVo role : DataPermissionHelper.ignore(roleService::selectRoleAll)) {
            if (role != null && roleKey.equals(role.getRoleKey())) {
                return role.getRoleId();
            }
        }
        return null;
    }

    /**
     * 解析审批任务的实际审批人（指定人直接取；角色池按角色 + 机构范围解析全部匹配用户）
     */
    private Map<Long, String> resolveTaskApprovers(SurveyApprovalTask task) {
        Map<Long, String> result = new LinkedHashMap<>();
        if (task == null) {
            return result;
        }
        if (task.getAssigneeId() != null) {
            String name = task.getAssigneeName();
            if (StringUtils.isBlank(name)) {
                name = displayName(DataPermissionHelper.ignore(() -> userService.selectUserById(task.getAssigneeId())));
            }
            if (StringUtils.isBlank(name)) {
                name = "用户" + task.getAssigneeId();
            }
            result.put(task.getAssigneeId(), name);
            return result;
        }
        return resolveRolePoolApprovers(task);
    }

    /**
     * 解析角色池任务的全部实际审批人（按角色 + 机构范围过滤）
     */
    private Map<Long, String> resolveRolePoolApprovers(SurveyApprovalTask task) {
        Map<Long, String> result = new LinkedHashMap<>();
        Long roleId = findRoleIdByKey(task.getRequiredRoleKey());
        if (roleId == null) {
            return result;
        }
        for (SysUserVo user : DataPermissionHelper.ignore(() -> userService.selectUsersByRoleId(roleId))) {
            if (user == null || user.getUserId() == null) {
                continue;
            }
            // DEPT 范围要求审批人属于任务所属科室；任务机构缺失时 fail-closed 不参与
            if ("DEPT".equals(task.getOrgScope())
                && (task.getOrgId() == null || !task.getOrgId().equals(user.getDeptId()))) {
                continue;
            }
            result.put(user.getUserId(), displayName(user));
        }
        return result;
    }

    /**
     * 收集某一审批层级的全部实际审批人（合并任务行解析结果；角色池任务即使已被认领也按角色全量解析）
     */
    private Map<Long, String> collectLevelApprovers(Long approvalId, int levelNo) {
        Map<Long, String> result = new LinkedHashMap<>();
        if (approvalId == null) {
            return result;
        }
        for (SurveyApprovalTask task : taskMapper.selectList(Wrappers.<SurveyApprovalTask>lambdaQuery()
            .eq(SurveyApprovalTask::getApprovalId, approvalId)
            .eq(SurveyApprovalTask::getLevelNo, levelNo))) {
            if (StringUtils.isNotBlank(task.getRequiredRoleKey())) {
                result.putAll(resolveRolePoolApprovers(task));
            } else if (task.getAssigneeId() != null) {
                String name = task.getAssigneeName();
                if (StringUtils.isBlank(name)) {
                    name = displayName(DataPermissionHelper.ignore(() -> userService.selectUserById(task.getAssigneeId())));
                }
                if (StringUtils.isBlank(name)) {
                    name = "用户" + task.getAssigneeId();
                }
                result.put(task.getAssigneeId(), name);
            }
        }
        return result;
    }

    /**
     * 审批待处理层级：向实际审批人发送待审批通知并生成待办（落库 + SSE）
     */
    private void notifyPendingLevel(SurveyApproval approval, SurveyVersionDto version, SurveyDto survey,
                                    int levelNo, String prevApproverName, String eventType) {
        List<SurveyApprovalTask> tasks = taskMapper.selectList(Wrappers.<SurveyApprovalTask>lambdaQuery()
            .eq(SurveyApprovalTask::getApprovalId, approval.getId())
            .eq(SurveyApprovalTask::getLevelNo, levelNo)
            .eq(SurveyApprovalTask::getStatus, TASK_PENDING));
        if (tasks.isEmpty()) {
            return;
        }
        String title = surveyTitle(version, survey);
        String submitterName = StringUtils.isBlank(approval.getSubmitterName()) ? "" : approval.getSubmitterName();
        String label = levelLabel(levelNo);
        String content;
        String todoTitle;
        // 文案按层级区分：一级提示提交人，二级及以上提示上一级审批人
        if (levelNo == 1) {
            content = "【提醒】问卷《" + title + "》待科室审批（提交人：" + submitterName + "），请及时审批";
            todoTitle = "问卷待科室审批";
        } else {
            String prevLabel = levelLabel(levelNo - 1);
            String prevName = StringUtils.isBlank(prevApproverName) ? submitterName : prevApproverName;
            content = "【提醒】问卷《" + title + "》待" + label + "审批（" + prevLabel + "审批人：" + prevName + "），请及时审批";
            todoTitle = "问卷待" + label + "审批";
        }
        // 按实际审批人去重（角色池多人/多任务可能命中同一人）后发送通知并生成待办
        Set<Long> notified = new LinkedHashSet<>();
        for (SurveyApprovalTask task : tasks) {
            for (Map.Entry<Long, String> entry : resolveTaskApprovers(task).entrySet()) {
                if (!notified.add(entry.getKey())) {
                    continue;
                }
                notificationService.sendNotification(entry.getKey(), entry.getValue(),
                    ISurveyNotificationService.MODULE_SURVEY_APPROVAL, eventType,
                    approval.getSurveyId(), approval.getVersionId(), todoTitle, content);
                notificationService.createTodo(entry.getKey(), entry.getValue(),
                    ISurveyNotificationService.MODULE_SURVEY_APPROVAL,
                    approval.getSurveyId(), approval.getVersionId(), approval.getId(),
                    task.getId(), levelNo, todoTitle, content);
            }
        }
    }

    /**
     * 层级审批通过通知：提交通知人 + 同节点其他审批人 + 下一节点待审批通知与待办
     */
    private void notifyPass(SurveyApproval approval, SurveyVersionDto version, SurveyDto survey,
                            int passedLevel, int nextLevel, Long actorId, String actorName) {
        String title = surveyTitle(version, survey);
        String curLabel = levelLabel(passedLevel);
        String nextLabel = levelLabel(nextLevel);
        Long submitterId = approval.getSubmitterId();
        // 通知提交人当前层级已通过并流转下一层
        if (submitterId != null) {
            String content = "【提醒】您提交的问卷《" + title + "》" + curLabel + "审批已通过（审批人："
                + actorName + "），已流转至" + nextLabel + "审批";
            notificationService.sendNotification(submitterId, approval.getSubmitterName(),
                ISurveyNotificationService.MODULE_SURVEY_APPROVAL,
                "L" + passedLevel + "_PASS_SUBMITTER", approval.getSurveyId(), approval.getVersionId(),
                "问卷审批通过", content);
        }
        // 通知同节点其他审批人（排除当前审批人与提交人）
        for (Map.Entry<Long, String> entry : collectLevelApprovers(approval.getId(), passedLevel).entrySet()) {
            if (entry.getKey().equals(actorId) || entry.getKey().equals(submitterId)) {
                continue;
            }
            String content = "【提醒】问卷《" + title + "》" + curLabel + "审批已通过（审批人："
                + actorName + "），已流转至" + nextLabel + "审批";
            notificationService.sendNotification(entry.getKey(), entry.getValue(),
                ISurveyNotificationService.MODULE_SURVEY_APPROVAL,
                "L" + passedLevel + "_PASS_OTHER", approval.getSurveyId(), approval.getVersionId(),
                "问卷审批通过", content);
        }
        // 为下一层审批人生成待审批通知与待办
        notifyPendingLevel(approval, version, survey, nextLevel, actorName,
            "L" + passedLevel + "_PASS_NEXT");
    }

    /**
     * 末级审批通过通知：提交人 + 同节点其他审批人；并失效该审批单剩余待办
     */
    private void notifyFinalPass(SurveyApproval approval, SurveyVersionDto version, SurveyDto survey,
                                 Long approverId, String approverName, int finalLevel) {
        String title = surveyTitle(version, survey);
        String label = levelLabel(finalLevel);
        Long submitterId = approval.getSubmitterId();
        // 通知提交人末级审批已通过
        if (submitterId != null) {
            String content = "【提醒】您提交的问卷《" + title + "》已通过" + label + "审批（审批人："
                + approverName + "）";
            notificationService.sendNotification(submitterId, approval.getSubmitterName(),
                ISurveyNotificationService.MODULE_SURVEY_APPROVAL,
                "L" + finalLevel + "_PASS_SUBMITTER", approval.getSurveyId(), approval.getVersionId(),
                "问卷审批通过", content);
        }
        // 通知末级其他审批人（排除当前审批人与提交人）
        for (Map.Entry<Long, String> entry : collectLevelApprovers(approval.getId(), finalLevel).entrySet()) {
            if (entry.getKey().equals(approverId) || entry.getKey().equals(submitterId)) {
                continue;
            }
            String content = "【提醒】问卷《" + title + "》" + label + "审批已通过（审批人："
                + approverName + "）";
            notificationService.sendNotification(entry.getKey(), entry.getValue(),
                ISurveyNotificationService.MODULE_SURVEY_APPROVAL,
                "L" + finalLevel + "_PASS_OTHER", approval.getSurveyId(), approval.getVersionId(),
                "问卷审批通过", content);
        }
        // 审批通过后失效该版本剩余待办
        notificationService.finishTodosByVersion(approval.getVersionId(), ISurveyNotificationService.TODO_INVALID);
    }

    /**
     * 审批驳回通知：提交人（带驳回意见）+ 同节点其他审批人
     */
    private void notifyReject(SurveyApproval approval, int levelNo, Long actorId, String actorName, String comment) {
        String title = StringUtils.isNotBlank(approval.getTitle()) ? approval.getTitle() : "问卷";
        String label = levelLabel(levelNo);
        Long submitterId = approval.getSubmitterId();
        // 通知提交人驳回结果及驳回意见
        if (submitterId != null) {
            String content = "【提醒】您提交的问卷《" + title + "》被" + label + "审批驳回（审批人："
                + actorName + "），驳回意见：" + comment + "，请修改后重新提交";
            notificationService.sendNotification(submitterId, approval.getSubmitterName(),
                ISurveyNotificationService.MODULE_SURVEY_APPROVAL,
                "L" + levelNo + "_REJECT_SUBMITTER", approval.getSurveyId(), approval.getVersionId(),
                "问卷审批驳回", content);
        }
        // 通知同节点其他审批人已驳回（排除当前审批人与提交人）
        for (Map.Entry<Long, String> entry : collectLevelApprovers(approval.getId(), levelNo).entrySet()) {
            if (entry.getKey().equals(actorId) || entry.getKey().equals(submitterId)) {
                continue;
            }
            String content = "【提醒】问卷《" + title + "》" + label + "审批已驳回（审批人："
                + actorName + "），已退回提交人修改";
            notificationService.sendNotification(entry.getKey(), entry.getValue(),
                ISurveyNotificationService.MODULE_SURVEY_APPROVAL,
                "L" + levelNo + "_REJECT_OTHER", approval.getSurveyId(), approval.getVersionId(),
                "问卷审批驳回", content);
        }
    }

    /**
     * 审批实例实体转 DTO（含分层任务列表）
     */
    private ApprovalDto toDto(SurveyApproval approval) {
        ApprovalDto dto = new ApprovalDto();
        dto.setId(approval.getId());
        dto.setSurveyId(approval.getSurveyId());
        dto.setVersionId(approval.getVersionId());
        dto.setVersionNo(approval.getVersionNo());
        dto.setTitle(approval.getTitle());
        dto.setStatus(approval.getStatus());
        dto.setFlowSnapshot(approval.getFlowSnapshot());
        dto.setCurrentLevel(approval.getCurrentLevel());
        dto.setTotalLevels(approval.getTotalLevels());
        dto.setOrgId(approval.getOrgId());
        dto.setOrgName(approval.getOrgName());
        dto.setSubmitterId(approval.getSubmitterId());
        dto.setSubmitterName(approval.getSubmitterName());
        dto.setSubmitNote(approval.getSubmitNote());
        dto.setSubmitSeq(approval.getSubmitSeq());
        dto.setSubmitTime(approval.getSubmitTime());
        dto.setFinishTime(approval.getFinishTime());
        dto.setCreateTime(approval.getCreateTime());
        List<ApprovalTaskDto> tasks = new ArrayList<>();
        for (SurveyApprovalTask task : taskMapper.selectList(Wrappers.<SurveyApprovalTask>lambdaQuery()
            .eq(SurveyApprovalTask::getApprovalId, approval.getId())
            .orderByAsc(SurveyApprovalTask::getLevelNo)
            .orderByAsc(SurveyApprovalTask::getId))) {
            tasks.add(toTaskDto(task));
        }
        dto.setTasks(tasks);
        return dto;
    }

    /**
     * 审批任务实体转 DTO
     */
    private ApprovalTaskDto toTaskDto(SurveyApprovalTask task) {
        ApprovalTaskDto dto = new ApprovalTaskDto();
        dto.setId(task.getId());
        dto.setApprovalId(task.getApprovalId());
        dto.setLevelNo(task.getLevelNo());
        dto.setTaskMode(task.getTaskMode());
        dto.setRequiredRoleKey(task.getRequiredRoleKey());
        dto.setOrgScope(task.getOrgScope());
        dto.setOrgId(task.getOrgId());
        dto.setOrgName(task.getOrgName());
        dto.setAssigneeId(task.getAssigneeId());
        dto.setAssigneeName(task.getAssigneeName());
        dto.setStatus(task.getStatus());
        dto.setActTime(task.getActTime());
        dto.setComment(task.getComment());
        dto.setCreateTime(task.getCreateTime());
        return dto;
    }

    /**
     * 查询问卷各版本最近一次审批的审批人与审批时间（按提交轮次取最新审批实例）
     */
    @Override
    public List<VersionApprovalBriefDto> listLatestApprovalBriefs(Long surveyId) {
        if (surveyId == null) {
            return List.of();
        }
        // 内部摘要查询忽略审批表数据权限：版本历史列表按问卷范围返回审批人摘要
        List<SurveyApproval> approvals = DataPermissionHelper.ignore(() -> approvalMapper.selectList(Wrappers.<SurveyApproval>lambdaQuery()
            .eq(SurveyApproval::getSurveyId, surveyId)
            .orderByAsc(SurveyApproval::getSubmitSeq)
            .orderByAsc(SurveyApproval::getId)));
        if (approvals.isEmpty()) {
            return List.of();
        }
        // 按版本归并最新一轮审批实例（查询按提交轮次升序，后者覆盖前者）
        Map<Long, SurveyApproval> latestByVersion = new HashMap<>();
        for (SurveyApproval approval : approvals) {
            if (approval.getVersionId() != null) {
                latestByVersion.put(approval.getVersionId(), approval);
            }
        }
        if (latestByVersion.isEmpty()) {
            return List.of();
        }
        List<Long> approvalIds = new ArrayList<>();
        for (SurveyApproval approval : latestByVersion.values()) {
            if (approval.getId() != null) {
                approvalIds.add(approval.getId());
            }
        }
        if (approvalIds.isEmpty()) {
            return List.of();
        }
        // 批量加载最新审批实例的全部任务
        Map<Long, List<SurveyApprovalTask>> tasksByApproval = new HashMap<>();
        for (SurveyApprovalTask task : taskMapper.selectList(Wrappers.<SurveyApprovalTask>lambdaQuery()
            .in(SurveyApprovalTask::getApprovalId, approvalIds))) {
            tasksByApproval.computeIfAbsent(task.getApprovalId(), key -> new ArrayList<>()).add(task);
        }
        // 每版本取代表性处理人任务与审批时间；未结束且无处理人任务时跳过
        List<VersionApprovalBriefDto> result = new ArrayList<>();
        for (Map.Entry<Long, SurveyApproval> entry : latestByVersion.entrySet()) {
            SurveyApproval approval = entry.getValue();
            SurveyApprovalTask task = pickApproverTask(tasksByApproval.getOrDefault(approval.getId(), List.of()));
            if (task == null && approval.getFinishTime() == null) {
                continue;
            }
            String approverName = task == null ? null : task.getAssigneeName();
            Date approveTime = task != null && task.getActTime() != null
                ? task.getActTime() : approval.getFinishTime();
            result.add(new VersionApprovalBriefDto(entry.getKey(), approverName, approveTime));
        }
        return result;
    }

    /**
     * 取审批实例中最具代表性的处理人任务（优先已处理任务的最高层级/最新操作）
     */
    private SurveyApprovalTask pickApproverTask(List<SurveyApprovalTask> tasks) {
        // 优先取已处理任务中层级最高/操作最新的任务；否则取有处理人名称的最新任务
        SurveyApprovalTask best = null;
        for (SurveyApprovalTask task : tasks) {
            if (isHandledTask(task) && (best == null || isLaterTask(task, best))) {
                best = task;
            }
        }
        if (best != null) {
            return best;
        }
        for (SurveyApprovalTask task : tasks) {
            if (StringUtils.isNotBlank(task.getAssigneeName())
                && (best == null || isLaterTask(task, best))) {
                best = task;
            }
        }
        return best;
    }

    /**
     * 判断审批任务是否已处理（通过或驳回）
     */
    private boolean isHandledTask(SurveyApprovalTask task) {
        return Integer.valueOf(1).equals(task.getStatus()) || Integer.valueOf(2).equals(task.getStatus());
    }

    /**
     * 比较两个审批任务的优先级：层级高优先，其次处理时间新优先，最后 ID 大优先
     */
    private boolean isLaterTask(SurveyApprovalTask candidate, SurveyApprovalTask current) {
        int candidateLevel = candidate.getLevelNo() == null ? 0 : candidate.getLevelNo();
        int currentLevel = current.getLevelNo() == null ? 0 : current.getLevelNo();
        if (candidateLevel != currentLevel) {
            return candidateLevel > currentLevel;
        }
        Date candidateTime = candidate.getActTime();
        Date currentTime = current.getActTime();
        if (candidateTime != null && currentTime != null) {
            int cmp = candidateTime.compareTo(currentTime);
            if (cmp != 0) {
                return cmp > 0;
            }
        } else if (candidateTime != null) {
            return true;
        } else if (currentTime != null) {
            return false;
        }
        long candidateId = candidate.getId() == null ? 0L : candidate.getId();
        long currentId = current.getId() == null ? 0L : current.getId();
        return candidateId > currentId;
    }
}
