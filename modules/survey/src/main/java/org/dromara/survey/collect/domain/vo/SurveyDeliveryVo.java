package org.dromara.survey.collect.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.collect.domain.dto.SurveyDeliveryDto;

/**
 * SurveyDelivery VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyDeliveryDto.class)
public class SurveyDeliveryVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 主键ID
     */
    private Long id;
    /**
     * 问卷 id
     */
    private Long surveyId;
    /**
     * 锁定版本 id（须为生效版本）
     */
    private Long versionId;
    /**
     * 任务名称
     */
    private String taskName;
    /**
     * 投放对象 1 患者（对外） 2 员工（对内）
     */
    private Integer targetType;
    /**
     * 定性范围：JSON：{deptIds:[], tags:[], filters:[...], userIds?:[], customFields:{}}
     */
    private String targetScope;
    /**
     * 有序渠道：H5_QR,SMS,WECOM,...
     */
    private String channelCodes;
    /**
     * 1 长期 2 一次性 3 周期
     */
    private Integer periodType;
    /**
     * 1 周 2 月 3 季 4 年（周期）
     */
    private Integer cycleType;
    /**
     * 投放窗口起（可空=长期）
     */
    private Date startTime;
    /**
     * 投放窗口止（可空=长期）
     */
    private Date endTime;
    /**
     * 目标回收量（回收量 >= 该值停止投放）
     */
    private Integer sampleTarget;
    /**
     * 回收量上限（可选，<= 该值停止）
     */
    private Integer sampleMax;
    /**
     * 最低样本阈值（提示用）
     */
    private Integer sampleMin;
    /**
     * 0 沿用问卷默认 1 完全匿名 2 半匿名 3 可追溯实名
     */
    private Integer anonymousOverride;
    /**
     * 1 立即手动 2 定时 3 条件 4 业务事件（触发规则生成）
     */
    private Integer triggerType;
    /**
     * 定时下发时间
     */
    private Date triggerTime;
    /**
     * 条件 JSON（trigger_type=3）
     */
    private String triggerCondition;
    /**
     * 来源触发规则（可空）
     */
    private Long ruleId;
    /**
     * 1 正常投放 2 工单复测
     */
    private Integer bizType;
    /**
     * 复测来源工单 id（biz_type=2 时必填）
     */
    private Long sourceTicketId;
    /**
     * 0 草稿 1 待生效 2 投放中 3 已停止 4 已达标 5 已结束 9 已取消
     */
    private Integer status;
    /**
     * 已回收计数冗余（含无效；提交事件 + 定时对账维护）
     */
    private Integer answerCount;
    /**
     * 有效回收计数（valid_flag=1；样本达标默认按此计数）
     */
    private Integer validAnswerCount;
    /**
     * 触达人数冗余（可选）
     */
    private Integer reachCount;
}
