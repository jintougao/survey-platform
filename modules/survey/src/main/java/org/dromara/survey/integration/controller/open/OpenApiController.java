package org.dromara.survey.integration.controller.open;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.ServletUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.web.core.BaseController;
import org.dromara.survey.collect.service.IAnswerService;
import org.dromara.survey.collect.domain.dto.AnswerDetailDto;
import org.dromara.survey.integration.service.IIntegrationService;
import org.dromara.survey.operation.service.ISurveyTicketService;
import org.dromara.survey.operation.domain.dto.TicketCreateDto;
import org.dromara.survey.operation.domain.dto.TicketCreateResultDto;
import org.dromara.survey.survey.domain.SurveyInfo;
import org.dromara.survey.survey.mapper.SurveyInfoMapper;
import org.dromara.survey.support.utils.JsonSupport;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 开放平台接口（AppKey + 签名 + 时间窗 + 限流；见设计 §5.3 开放接口）
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/open")
public class OpenApiController extends BaseController {

    private final IIntegrationService integrationService;
    private final SurveyInfoMapper surveyInfoMapper;
    private final IAnswerService answerService;
    private final ISurveyTicketService ticketService;

    /**
     * 开放接口统一鉴权：校验签名、时间窗与限流
     */
    private void auth(String appKey, String timestamp, String nonce, String sign, String body, String path, String method) {
        integrationService.verifyOpenRequest(appKey, timestamp, nonce, sign, body, path, method, ServletUtils.getClientIP());
    }

    /**
     * 开放接口：查询已发布问卷列表
     */
    @GetMapping("/survey/list")
    public R<List<Map<String, Object>>> surveyList(@RequestHeader("X-App-Key") String appKey,
                                                   @RequestHeader("X-Timestamp") String timestamp,
                                                   @RequestHeader("X-Nonce") String nonce,
                                                   @RequestHeader("X-Sign") String sign) {
        auth(appKey, timestamp, nonce, sign, "", "/open/survey/list", "GET");
        List<Map<String, Object>> result = new ArrayList<>();
        for (SurveyInfo survey : surveyInfoMapper.selectList(Wrappers.<SurveyInfo>lambdaQuery()
            .ne(SurveyInfo::getStatus, 9).orderByDesc(SurveyInfo::getId))) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("surveyId", survey.getId());
            row.put("title", survey.getTitle());
            row.put("status", survey.getStatus());
            row.put("activeVersionId", survey.getActiveVersionId());
            result.add(row);
        }
        return R.ok(result);
    }

    /**
     * 开放接口：查询答卷详情
     */
    @GetMapping("/survey/answer/{id}")
    public R<Map<String, Object>> answerDetail(@PathVariable Long id,
                                              @RequestHeader("X-App-Key") String appKey,
                                              @RequestHeader("X-Timestamp") String timestamp,
                                              @RequestHeader("X-Nonce") String nonce,
                                              @RequestHeader("X-Sign") String sign) {
        auth(appKey, timestamp, nonce, sign, "", "/open/survey/answer/" + id, "GET");
        AnswerDetailDto detail = answerService.answerDetail(id, false);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("answerId", detail.getAnswer().getId());
        result.put("surveyId", detail.getAnswer().getSurveyId());
        result.put("versionId", detail.getAnswer().getVersionId());
        result.put("satisfactionScore", detail.getAnswer().getSatisfactionScore());
        result.put("submitTime", detail.getAnswer().getSubmitTime());
        result.put("bizKey", detail.getAnswer().getBizKey());
        result.put("items", detail.getItems());
        return R.ok(result);
    }

    /**
     * 开放接口：创建工单（支持幂等键）
     */
    @PostMapping("/ticket/create")
    public R<TicketCreateResultDto> createTicket(@RequestHeader("X-App-Key") String appKey,
                                                 @RequestHeader("X-Timestamp") String timestamp,
                                                 @RequestHeader("X-Nonce") String nonce,
                                                 @RequestHeader("X-Sign") String sign,
                                                 @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
                                                 @RequestBody(required = false) String rawBody) {
        // 验签必须基于原始请求体（canonical 内为 sha256_hex(rawBody)），不能使用反序列化后的 Map 字符串
        String body = rawBody == null ? "" : rawBody;
        auth(appKey, timestamp, nonce, sign, body, "/open/ticket/create", "POST");
        JsonNode node = StringUtils.isBlank(body) ? null : JsonSupport.parse(body);
        if (node != null && !node.isObject()) {
            throw new ServiceException("请求体必须为 JSON 对象", 40001);
        }
        TicketCreateDto dto = new TicketCreateDto();
        dto.setTitle(text(node, "title", "外部工单"));
        dto.setSourceType(7);
        dto.setSourceRefId(longVal(node, "sourceRefId"));
        dto.setSourceDesc(text(node, "sourceDesc", null));
        dto.setRequirement(text(node, "requirement", null));
        dto.setIssueTag(text(node, "issueTag", null));
        dto.setRuleCode(text(node, "ruleCode", null));
        dto.setRespDeptId(longVal(node, "respDeptId"));
        dto.setRespDeptName(text(node, "respDeptName", null));
        dto.setPriority(intVal(node, "priority"));
        // 设计文档示例字段名为 type，同时兼容 ticketType
        Integer ticketType = intVal(node, "ticketType");
        dto.setTicketType(ticketType != null ? ticketType : intVal(node, "type"));
        dto.setIdempotencyKey(idempotencyKey);
        return R.ok(ticketService.create(dto));
    }

    /**
     * 读取 JSON 对象的文本字段，缺失时返回默认值
     */
    private String text(JsonNode node, String field, String defaultValue) {
        if (node == null || !node.hasNonNull(field)) {
            return defaultValue;
        }
        return node.get(field).asText();
    }

    /**
     * 读取 JSON 对象的长整型字段
     */
    private Long longVal(JsonNode node, String field) {
        if (node == null || !node.hasNonNull(field)) {
            return null;
        }
        JsonNode value = node.get(field);
        return value.isNumber() ? value.asLong() : null;
    }

    /**
     * 读取 JSON 对象的整型字段
     */
    private Integer intVal(JsonNode node, String field) {
        if (node == null || !node.hasNonNull(field)) {
            return null;
        }
        JsonNode value = node.get(field);
        return value.isNumber() ? value.asInt() : null;
    }

    /**
     * 开放接口：接收外部事件
     */
    @PostMapping("/event/{eventCode}")
    public R<Void> event(@PathVariable String eventCode,
                         @RequestHeader("X-App-Key") String appKey,
                         @RequestHeader("X-Timestamp") String timestamp,
                         @RequestHeader("X-Nonce") String nonce,
                         @RequestHeader("X-Sign") String sign,
                         @RequestBody(required = false) String body) {
        auth(appKey, timestamp, nonce, sign, body == null ? "" : body, "/open/event/" + eventCode, "POST");
        integrationService.acceptEvent(eventCode, body);
        return R.ok();
    }

    /**
     * 开放接口：HIS 患者信息查询（占位适配器）
     */
    @GetMapping("/his/patient/{id}")
    public R<Map<String, Object>> hisPatient(@PathVariable String id) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("patientId", id);
        result.put("placeholder", true);
        result.put("message", "HIS 患者信息为占位接口（P2 阶段真实对接）");
        return R.ok(result);
    }

    /**
     * 开放接口：HR 员工信息查询（占位适配器）
     */
    @GetMapping("/hr/employee/{id}")
    public R<Map<String, Object>> hrEmployee(@PathVariable String id) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("employeeId", id);
        result.put("placeholder", true);
        result.put("message", "HR 员工信息为占位接口（P2 阶段真实对接）");
        return R.ok(result);
    }

    /**
     * 开放接口：企业微信待办推送（占位适配器）
     */
    @PostMapping("/wecom/todo")
    public R<Map<String, Object>> wecomTodo(@RequestBody Map<String, Object> body) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("placeholder", true);
        result.put("channel", "WECOM");
        result.put("message", "企业微信待办为占位适配器，返回模拟受理成功");
        return R.ok(result);
    }

    /**
     * 开放接口：公众号模板消息推送（占位适配器）
     */
    @PostMapping("/wechat/message")
    public R<Map<String, Object>> wechatMessage(@RequestBody Map<String, Object> body) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("placeholder", true);
        result.put("channel", "WECHAT_MP");
        result.put("message", "公众号模板消息为占位适配器，返回模拟受理成功");
        return R.ok(result);
    }

    /**
     * 开放接口：短信发送（占位适配器）
     */
    @PostMapping("/sms/send")
    public R<Map<String, Object>> smsSend(@RequestBody Map<String, Object> body) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("placeholder", true);
        result.put("channel", "SMS");
        result.put("batchNo", "SIM" + System.currentTimeMillis());
        result.put("message", "短信发送为占位适配器，返回模拟受理成功");
        return R.ok(result);
    }

    /**
     * 开放接口：OA 整改待办推送（占位适配器）
     */
    @PostMapping("/oa/todo")
    public R<Map<String, Object>> oaTodo(@RequestBody Map<String, Object> body) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("placeholder", true);
        result.put("channel", "OA_TODO");
        result.put("message", "OA 整改待办为占位适配器（P2 阶段）");
        return R.ok(result);
    }

    /**
     * 开放接口：统一身份认证授权（占位适配器）
     */
    @GetMapping("/sso/authorize")
    public R<Map<String, Object>> ssoAuthorize() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("placeholder", true);
        result.put("message", "统一身份认证 SSO 待接入（依协议待定）");
        return R.ok(result);
    }
}
