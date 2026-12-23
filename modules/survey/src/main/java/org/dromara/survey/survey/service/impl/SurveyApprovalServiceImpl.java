package org.dromara.survey.survey.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.model.LoginUser;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.system.domain.vo.SysRoleVo;
import org.dromara.system.domain.vo.SysUserVo;
import org.dromara.system.service.ISysRoleService;
import org.dromara.system.service.ISysUserService;
import org.dromara.survey.survey.event.SurveyPublishedEvent;
import org.dromara.survey.survey.domain.SurveyApproval;
import org.dromara.survey.survey.domain.SurveyApprovalTask;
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
import org.dromara.survey.survey.domain.dto.ApprovalSubmitResultDto;
import org.dromara.survey.survey.domain.dto.ApprovalTaskDto;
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

    private final SurveyApprovalMapper approvalMapper;
    private final SurveyApprovalTaskMapper taskMapper;
    private final ISysRoleService roleService;
    private final ISysUserService userService;
    private final ISurveyVersionService versionService;
    private final ISurveyQuestionService questionService;
    private final ISurveyService surveyService;
    private final ISurveyTextService textService;
    private final ISurveyApprovalFlowService flowService;
    private final ApplicationEventPublisher eventPublisher;

    private record FlowNode(int level, String roleKey, List<Long> userIds, String orgScope) {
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
        if (!VersionStatusEnum.DRAFT.getCode().equals(version.getStatus())
            && !VersionStatusEnum.REJECTED.getCode().equals(version.getStatus())) {
            throw new ServiceException("仅草稿或已驳回版本可提交审批");
        }
        long questionCount = questionService.countEnabledQuestions(versionId);
        if (questionCount == 0) {
            throw new ServiceException("请先添加题目");
        }
        Long running = approvalMapper.selectCount(Wrappers.<SurveyApproval>lambdaQuery()
            .eq(SurveyApproval::getVersionId, versionId)
            .eq(SurveyApproval::getStatus, APPROVAL_RUNNING));
        if (running != null && running > 0) {
            throw new ServiceException("该版本已有审批中的申请");
        }
        SurveyDto survey = surveyService.getBasic(version.getSurveyId());
        // §5.12 提交审批译文完整性门禁：版本所选语言（supportLangs ∪ defaultLang）译文须全部确认
        validateTranslations(version);
        // §5.2 / §5.16 版本设置与逻辑规则配置态校验（提交审批前必须通过）
        versionService.validateSettingsForSubmit(versionId);
        questionService.validateQuestionConfigForSubmit(versionId);
        List<FlowNode> nodes = resolveNodes(survey);
        // §3.5.1 orgScope=DEPT 要求问卷归属科室非空
        if (survey.getDeptId() == null && nodes.stream().anyMatch(n -> "DEPT".equals(n.orgScope()))) {
            throw new ServiceException("问卷归属科室为空，无法匹配科室审批人");
        }
        int totalLevels = nodes.stream().mapToInt(FlowNode::level).max().orElse(2);
        Date now = new Date();
        SurveyApproval approval = new SurveyApproval();
        approval.setSurveyId(version.getSurveyId());
        approval.setVersionId(versionId);
        approval.setVersionNo(version.getVersionNo());
        approval.setTitle(version.getTitle() != null ? version.getTitle() : survey.getTitle());
        approval.setStatus(APPROVAL_RUNNING);
        approval.setFlowSnapshot(buildSnapshot(nodes));
        approval.setCurrentLevel(1);
        approval.setTotalLevels(totalLevels);
        approval.setOrgId(survey.getDeptId());
        approval.setOrgName(survey.getDeptName());
        approval.setSubmitterId(user.getUserId());
        approval.setSubmitterName(displayName(user));
        approval.setSubmitNote(submitNote);
        approval.setSubmitSeq(nextSubmitSeq(versionId));
        approval.setSubmitTime(now);
        approval.setCreateTime(now);
        approvalMapper.insert(approval);

        List<String> autoPassed = new ArrayList<>();
        ApprovalActor submitter = new ApprovalActor(user.getUserId(), displayName(user), rolesOf(user), user.getDeptId());
        Map<String, String> roleNames = loadRoleNames();
        int level = 1;
        while (level <= totalLevels) {
            autoPassed.addAll(createTasksForLevel(approval, nodes, level, submitter, now, roleNames));
            if (allTasksDone(approval.getId(), level)) {
                level++;
            } else {
                break;
            }
        }
        if (level > totalLevels) {
            approval.setCurrentLevel(totalLevels);
            complete(approval, version, survey, now);
            return new ApprovalSubmitResultDto(approval.getId(), VersionStatusEnum.ACTIVE.getCode(), autoPassed);
        }
        approval.setCurrentLevel(level);
        approvalMapper.updateById(approval);
        versionService.markPendingApproval(versionId, now);
        if (survey.getActiveVersionId() == null) {
            surveyService.markPendingApprovalIfNoActiveVersion(survey.getId());
        }
        return new ApprovalSubmitResultDto(approval.getId(), VersionStatusEnum.PENDING_APPROVAL.getCode(), autoPassed);
    }

    /**
     * 审批通过当前任务（同层全部通过则流转下一层，末级通过则版本生效）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approve(Long taskId, String comment) {
        LoginUser user = requireLoginUser();
        SurveyApprovalTask task = requirePendingTask(taskId);
        if (!canAct(task, user)) {
            throw new ServiceException("无权审批该任务");
        }
        SurveyApproval approval = approvalMapper.selectById(task.getApprovalId());
        if (approval == null || !Integer.valueOf(APPROVAL_RUNNING).equals(approval.getStatus())) {
            throw new ServiceException("审批实例已结束");
        }
        Date now = new Date();
        task.setStatus(TASK_PASSED);
        task.setActTime(now);
        task.setAssigneeId(user.getUserId());
        task.setAssigneeName(displayName(user));
        task.setComment(comment);
        taskMapper.updateById(task);
        if (!allTasksDone(approval.getId(), task.getLevelNo())) {
            return;
        }
        SurveyVersionDto version = versionService.getVersion(approval.getVersionId());
        SurveyDto survey = surveyService.findBasic(approval.getSurveyId());
        List<FlowNode> nodes = parseNodes(approval.getFlowSnapshot());
        // 逐层激活时的自动通过判定以「提交人」为准（而非当前审批人），任务落库时间取提交时间
        ApprovalActor submitter = loadSubmitter(approval);
        Date actTime = approval.getSubmitTime() != null ? approval.getSubmitTime() : now;
        Map<String, String> roleNames = loadRoleNames();
        int nextLevel = task.getLevelNo() + 1;
        int totalLevels = approval.getTotalLevels() == null ? task.getLevelNo() : approval.getTotalLevels();
        while (nextLevel <= totalLevels) {
            createTasksForLevel(approval, nodes, nextLevel, submitter, actTime, roleNames);
            if (allTasksDone(approval.getId(), nextLevel)) {
                nextLevel++;
            } else {
                break;
            }
        }
        if (nextLevel > totalLevels) {
            approval.setCurrentLevel(totalLevels);
            complete(approval, version, survey, now);
        } else {
            approval.setCurrentLevel(nextLevel);
            approvalMapper.updateById(approval);
        }
    }

    /**
     * 审批驳回当前任务（版本置为已驳回并失效其余待办）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reject(Long taskId, String comment) {
        LoginUser user = requireLoginUser();
        if (StringUtils.isBlank(comment)) {
            throw new ServiceException("驳回必须填写审批意见");
        }
        SurveyApprovalTask task = requirePendingTask(taskId);
        if (!canAct(task, user)) {
            throw new ServiceException("无权审批该任务");
        }
        SurveyApproval approval = approvalMapper.selectById(task.getApprovalId());
        if (approval == null || !Integer.valueOf(APPROVAL_RUNNING).equals(approval.getStatus())) {
            throw new ServiceException("审批实例已结束");
        }
        Date now = new Date();
        task.setStatus(TASK_REJECTED);
        task.setActTime(now);
        task.setAssigneeId(user.getUserId());
        task.setAssigneeName(displayName(user));
        task.setComment(comment);
        taskMapper.updateById(task);

        approval.setStatus(APPROVAL_REJECTED);
        approval.setFinishTime(now);
        approvalMapper.updateById(approval);
        invalidatePendingTasks(approval.getId());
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
        SurveyApproval approval = approvalMapper.selectById(approvalId);
        if (approval == null) {
            throw new ServiceException("审批实例不存在");
        }
        if (!user.getUserId().equals(approval.getSubmitterId())) {
            throw new ServiceException("仅提交人可撤回");
        }
        if (!Integer.valueOf(APPROVAL_RUNNING).equals(approval.getStatus())) {
            throw new ServiceException("当前审批不可撤回");
        }
        Date now = new Date();
        approval.setStatus(APPROVAL_WITHDRAWN);
        approval.setFinishTime(now);
        approvalMapper.updateById(approval);
        invalidatePendingTasks(approval.getId());
        versionService.revertPendingToDraft(approval.getVersionId());
        SurveyDto survey = surveyService.findBasic(approval.getSurveyId());
        if (survey != null && survey.getActiveVersionId() == null) {
            surveyService.markDraftIfNoActiveVersion(approval.getSurveyId());
        }
    }

    /**
     * 查询版本的全部审批记录（按提交轮次升序）
     */
    @Override
    public List<ApprovalDto> listByVersion(Long versionId) {
        List<SurveyApproval> approvals = approvalMapper.selectList(Wrappers.<SurveyApproval>lambdaQuery()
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
        Set<String> roles = rolesOf(user);
        LambdaQueryWrapper<SurveyApprovalTask> lqw = Wrappers.<SurveyApprovalTask>lambdaQuery()
            .eq(SurveyApprovalTask::getStatus, TASK_PENDING);
        if (roles.isEmpty()) {
            lqw.eq(SurveyApprovalTask::getAssigneeId, user.getUserId());
        } else {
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
        lqw.orderByDesc(SurveyApprovalTask::getCreateTime);
        List<ApprovalTaskDto> result = new ArrayList<>();
        for (SurveyApprovalTask task : taskMapper.selectList(lqw)) {
            result.add(toTaskDto(task));
        }
        return result;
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
        SurveyApproval last = approvalMapper.selectOne(Wrappers.<SurveyApproval>lambdaQuery()
            .eq(SurveyApproval::getVersionId, versionId)
            .orderByDesc(SurveyApproval::getSubmitSeq)
            .last("limit 1"));
        return last == null || last.getSubmitSeq() == null ? 1 : last.getSubmitSeq() + 1;
    }

    /**
     * 解析问卷适用的审批节点（优先科室配置，其次全局默认配置）
     */
    private List<FlowNode> resolveNodes(SurveyDto survey) {
        ApprovalFlowDto flow = flowService.resolveActiveFlow(survey.getDeptId());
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
        nodes.add(new FlowNode(1, t1 == 1 ? v1.trim() : null, t1 == 2 ? parseUserIds(v1) : List.of(), "DEPT"));
        nodes.add(new FlowNode(2, t2 == 1 ? v2.trim() : null, t2 == 2 ? parseUserIds(v2) : List.of(), "GLOBAL"));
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
                        ids, n.path("orgScope").asText("GLOBAL")));
                }
            }
        } catch (Exception e) {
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
        for (FlowNode node : nodes) {
            if (node.level() != level) {
                continue;
            }
            if (matches(node, submitter, approval.getOrgId())) {
                // §3.5.1 提交人即当前层审批人：写一条已通过任务（assignee=提交人、act_time=提交时间、comment=提示语）
                String msg = autoPassMessage(node, roleNames);
                insertTask(approval, node, TASK_PASSED, submitter.userId(), submitter.name(), msg, actTime);
                autoPassed.add(msg);
            } else if (!node.userIds().isEmpty()) {
                // 指定用户审批：每个用户一条待办任务（或签）
                for (Long uid : node.userIds()) {
                    insertTask(approval, node, TASK_PENDING, uid, null, null, actTime);
                }
            } else {
                // 角色池审批：assignee 为空，由具备角色（且符合机构范围）的审批人认领
                insertTask(approval, node, TASK_PENDING, null, null, null, actTime);
            }
        }
        return autoPassed;
    }

    /**
     * 写入单条审批任务
     */
    private void insertTask(SurveyApproval approval, FlowNode node, int status, Long assigneeId,
                            String assigneeName, String comment, Date now) {
        SurveyApprovalTask task = new SurveyApprovalTask();
        task.setApprovalId(approval.getId());
        task.setLevelNo(node.level());
        task.setTaskMode(1);
        task.setRequiredRoleKey(node.roleKey());
        task.setOrgScope(node.orgScope());
        task.setOrgId(approval.getOrgId());
        task.setOrgName(approval.getOrgName());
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

    /** 加载 roleKey → roleName 映射（生成自动通过提示语） */
    private Map<String, String> loadRoleNames() {
        Map<String, String> map = new HashMap<>();
        for (SysRoleVo role : roleService.selectRoleAll()) {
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
        Set<String> roles = roleService.selectRolePermissionByUserId(submitterId);
        SysUserVo sysUser = userService.selectUserById(submitterId);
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
     * 完成审批：审批单通过、旧版本置为已替代、当前版本生效并发布事件
     */
    private void complete(SurveyApproval approval, SurveyVersionDto version, SurveyDto survey, Date now) {
        approval.setStatus(APPROVAL_PASSED);
        approval.setFinishTime(now);
        approvalMapper.updateById(approval);
        if (survey != null && survey.getActiveVersionId() != null
            && !survey.getActiveVersionId().equals(version.getId())) {
            versionService.markSuperseded(survey.getActiveVersionId());
        }
        versionService.activateVersion(version.getId(), now);
        if (survey != null) {
            surveyService.publishVersion(survey.getId(), version.getId(), version.getVersionNo(), version.getTitle());
        }
        // §3.0.6.1 事务提交后发布 SurveyPublishedEvent（监听方：投放域自动下发 + 事件 Outbox）
        eventPublisher.publishEvent(new SurveyPublishedEvent(
            version.getSurveyId(), version.getId(),
            version.getAutoDispatch() == null ? 0 : version.getAutoDispatch(),
            version.getDispatchDefaultJson() == null ? null : String.valueOf(version.getDispatchDefaultJson().hashCode()),
            now));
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
        List<SurveyApproval> approvals = approvalMapper.selectList(Wrappers.<SurveyApproval>lambdaQuery()
            .eq(SurveyApproval::getSurveyId, surveyId)
            .orderByAsc(SurveyApproval::getSubmitSeq)
            .orderByAsc(SurveyApproval::getId));
        if (approvals.isEmpty()) {
            return List.of();
        }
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
        Map<Long, List<SurveyApprovalTask>> tasksByApproval = new HashMap<>();
        for (SurveyApprovalTask task : taskMapper.selectList(Wrappers.<SurveyApprovalTask>lambdaQuery()
            .in(SurveyApprovalTask::getApprovalId, approvalIds))) {
            tasksByApproval.computeIfAbsent(task.getApprovalId(), key -> new ArrayList<>()).add(task);
        }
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
