package org.dromara.survey.integration.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.integration.domain.dto.SurveyWebhookLogDto;

/**
 * SurveyWebhookLog VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyWebhookLogDto.class)
public class SurveyWebhookLogVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 主键ID
     */
    private Long id;
    /**
     * 事件
     */
    private String event;
    /**
     * 回调地址
     */
    private String callbackUrl;
    /**
     * 响应码
     */
    private Integer responseCode;
    /**
     * 耗时（毫秒）
     */
    private Integer costMs;
    /**
     * 0 成功 1 失败
     */
    private Integer result;
    /**
     * 重试次数
     */
    private Integer retryCount;
    /**
     * 时间
     */
    private Date createTime;
}
