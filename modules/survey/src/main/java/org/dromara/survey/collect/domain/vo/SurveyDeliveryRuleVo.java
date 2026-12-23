package org.dromara.survey.collect.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.collect.domain.dto.SurveyDeliveryRuleDto;

/**
 * SurveyDeliveryRule VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyDeliveryRuleDto.class)
public class SurveyDeliveryRuleVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 主键ID
     */
    private Long id;
    /**
     * 目标问卷 id
     */
    private Long surveyId;
    /**
     * 目标版本 id
     */
    private Long versionId;
    /**
     * 规则名称
     */
    private String ruleName;
    /**
     * 触发事件（字典 survey_trigger_event）
     */
    private String triggerEvent;
    /**
     * 触发条件 JSON（可空）
     */
    private String triggerCondition;
    /**
     * 渠道顺序（多选、有序，失败自动切换下一个）
     */
    private String channelOrder;
    /**
     * 触发延迟（小时）
     */
    private Integer delayHours;
    /**
     * 去重间隔（天）
     */
    private Integer dedupIntervalDays;
    /**
     * 1 启用 0 停用
     */
    private Integer enabled;
}
