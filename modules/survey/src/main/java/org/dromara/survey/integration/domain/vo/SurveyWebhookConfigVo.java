package org.dromara.survey.integration.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.integration.domain.dto.SurveyWebhookConfigDto;

/**
 * SurveyWebhookConfig VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyWebhookConfigDto.class)
public class SurveyWebhookConfigVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 主键ID
     */
    private Long id;
    /**
     * 回调地址
     */
    private String callbackUrl;
    /**
     * 签名密钥（加密）
     */
    private String signSecret;
    /**
     * 订阅事件（如 survey.submit,ticket.closed,sample.reached）
     */
    private String events;
    /**
     * 1 启用 0 停用
     */
    private Integer enabled;
}
