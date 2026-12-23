package org.dromara.survey.integration.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.integration.domain.dto.SurveyOpenCallLogDto;

/**
 * SurveyOpenCallLog VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyOpenCallLogDto.class)
public class SurveyOpenCallLogVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 主键ID
     */
    private Long id;
    /**
     * AppKey
     */
    private String appKey;
    /**
     * 接口路径
     */
    private String apiPath;
    /**
     * HTTP 方法
     */
    private String method;
    /**
     * 请求时间
     */
    private Date requestTime;
    /**
     * 响应状态码
     */
    private Integer responseStatus;
    /**
     * 耗时（毫秒）
     */
    private Integer costMs;
    /**
     * 客户端 IP
     */
    private String clientIp;
    /**
     * 请求摘要
     */
    private String reqSummary;
}
