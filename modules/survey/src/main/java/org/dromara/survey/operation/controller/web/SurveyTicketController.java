package org.dromara.survey.operation.controller.web;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.survey.operation.domain.vo.*;
import org.dromara.survey.operation.domain.vo.TicketCreateResultVo;
import org.dromara.survey.operation.service.ISurveyTicketService;
import org.dromara.survey.operation.domain.dto.SurveyTicketDto;
import org.dromara.survey.operation.domain.dto.TicketActionDto;
import org.dromara.survey.operation.domain.dto.TicketCandidateDto;
import org.dromara.survey.operation.domain.dto.TicketCreateDto;
import org.dromara.survey.operation.domain.dto.TicketDetailDto;
import org.dromara.survey.support.crud.VoConverter;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import org.dromara.common.idempotent.annotation.RepeatSubmit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 工单（整改/通知）
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/web/ticket")
public class SurveyTicketController extends BaseController {

    private final ISurveyTicketService ticketService;

    /**
     * 分页查询工单列表
     */
    @SaCheckPermission("survey:ticket:list")
    @GetMapping("/page")
    public TableDataInfo<SurveyTicketVo> page(SurveyTicketVo reqVo, PageQuery pageQuery) {
        Page<SurveyTicketDto> page = ticketService.page(VoConverter.toDto(reqVo, SurveyTicketDto.class), pageQuery);
        return TableDataInfo.build(page.convert(dto -> VoConverter.toVo(dto, SurveyTicketVo.class)));
    }

    /**
     * 查询待建单候选列表
     */
    @SaCheckPermission("survey:ticket:list")
    @GetMapping("/candidates")
    public R<List<TicketCandidateVo>> candidates() {
        List<TicketCandidateDto> list = ticketService.candidates();
        List<TicketCandidateVo> result = new ArrayList<>();
        for (TicketCandidateDto dto : list) {
            result.add(VoConverter.toVo(dto, TicketCandidateVo.class));
        }
        return R.ok(result);
    }

    /**
     * 查询工单详情（含流转记录与来源记录）
     */
    @SaCheckPermission("survey:ticket:list")
    @GetMapping("/{id}")
    public R<TicketDetailVo> detail(@PathVariable Long id) {
        TicketDetailDto detail = ticketService.detail(id);
        TicketDetailVo vo = new TicketDetailVo();
        vo.setTicket(VoConverter.toVo(detail.getTicket(), SurveyTicketVo.class));
        vo.setFlows(VoConverter.toVoList(detail.getFlows(), SurveyTicketFlowVo.class));
        vo.setSources(VoConverter.toVoList(detail.getSources(), SurveyTicketSourceVo.class));
        return R.ok(vo);
    }

    /**
     * 新建工单（支持幂等键）
     */
    @SaCheckPermission("survey:ticket:add")
    @Log(title = "工单", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<TicketCreateResultVo> add(@Validated @RequestBody SurveyTicketVo reqVo,
                                       @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        TicketCreateDto dto = new TicketCreateDto();
        dto.setTicketType(reqVo.getTicketType());
        dto.setTitle(reqVo.getTitle());
        dto.setRespDeptId(reqVo.getRespDeptId());
        dto.setRespDeptName(reqVo.getRespDeptName());
        dto.setDueDate(reqVo.getDueDate());
        dto.setPriority(reqVo.getPriority());
        dto.setSourceType(reqVo.getSourceType());
        dto.setSourceRefId(reqVo.getSourceRefId());
        dto.setSourceDesc(reqVo.getSourceDesc());
        dto.setRequirement(reqVo.getRequirement());
        dto.setIssueTag(reqVo.getIssueTag());
        dto.setProcessorId(reqVo.getProcessorId());
        dto.setProcessorName(reqVo.getProcessorName());
        dto.setRecheckFlag(reqVo.getRecheckFlag());
        dto.setRuleCode(reqVo.getRuleCode());
        dto.setIdempotencyKey(idempotencyKey);
        return R.ok(VoConverter.toVo(ticketService.create(dto), TicketCreateResultVo.class));
    }

    /**
     * 修改工单信息
     */
    @SaCheckPermission("survey:ticket:edit")
    @Log(title = "工单", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/{id}")
    public R<Void> edit(@PathVariable Long id, @Validated @RequestBody SurveyTicketVo reqVo) {
        SurveyTicketDto dto = VoConverter.toDto(reqVo, SurveyTicketDto.class);
        dto.setId(id);
        ticketService.update(dto, null);
        return R.ok();
    }

    /**
     * 开始整改
     */
    @SaCheckPermission("survey:ticket:edit")
    @Log(title = "工单（整改/通知）", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/start")
    public R<Void> start(@PathVariable Long id, @Validated @RequestBody(required = false) TicketActionVo reqVo) {
        ticketService.start(id, VoConverter.toDto(reqVo, TicketActionDto.class));
        return R.ok();
    }

    /**
     * 提交整改反馈
     */
    @SaCheckPermission("survey:ticket:edit")
    @Log(title = "工单（整改/通知）", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/submit")
    public R<Void> submit(@PathVariable Long id, @Validated @RequestBody(required = false) TicketActionVo reqVo) {
        ticketService.submit(id, VoConverter.toDto(reqVo, TicketActionDto.class));
        return R.ok();
    }

    /**
     * 审批通过并闭环工单
     */
    @SaCheckPermission("survey:ticket:approve")
    @Log(title = "工单（整改/通知）", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/approve")
    public R<Void> approve(@PathVariable Long id, @Validated @RequestBody(required = false) TicketActionVo reqVo) {
        ticketService.approve(id, VoConverter.toDto(reqVo, TicketActionDto.class));
        return R.ok();
    }

    /**
     * 驳回整改反馈
     */
    @SaCheckPermission("survey:ticket:reject")
    @Log(title = "工单（整改/通知）", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/reject")
    public R<Void> reject(@PathVariable Long id, @Validated @RequestBody TicketActionVo reqVo) {
        ticketService.reject(id, VoConverter.toDto(reqVo, TicketActionDto.class));
        return R.ok();
    }

    /**
     * 已阅通知工单
     */
    @SaCheckPermission("survey:ticket:read")
    @Log(title = "工单（整改/通知）", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/read")
    public R<Void> read(@PathVariable Long id) {
        ticketService.read(id);
        return R.ok();
    }

    /**
     * 合并来源工单
     */
    @SaCheckPermission("survey:ticket:edit")
    @Log(title = "工单（整改/通知）", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/merge")
    public R<Void> merge(@PathVariable Long id, @RequestParam Long sourceTicketId) {
        ticketService.merge(id, sourceTicketId);
        return R.ok();
    }

    /**
     * 发起复测投放
     */
    @SaCheckPermission("survey:ticket:edit")
    @Log(title = "工单（整改/通知）", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/recheck")
    public R<Long> recheck(@PathVariable Long id, @RequestBody Map<String, Long> body) {
        Long surveyId = body == null ? null : body.get("surveyId");
        Long versionId = body == null ? null : body.get("versionId");
        return R.ok(ticketService.recheck(id, surveyId, versionId, "复测投放-" + id));
    }

    /**
     * 查询复测进度
     */
    @SaCheckPermission("survey:ticket:list")
    @GetMapping("/{id}/recheck")
    public R<Map<String, Object>> recheckProgress(@PathVariable Long id) {
        return R.ok(ticketService.recheckProgress(id));
    }

    /**
     * 补推工单闭环事件
     */
    @SaCheckPermission("survey:ticket:edit")
    @Log(title = "工单（整改/通知）", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/resend-webhook")
    public R<Void> resendWebhook(@PathVariable Long id) {
        ticketService.resendWebhook(id);
        return R.ok();
    }
}
