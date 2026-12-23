package org.dromara.survey.integration.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import org.dromara.survey.integration.domain.dto.SurveyOpenAppDto;

/**
 * SurveyOpenApp VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyOpenAppDto.class)
public class SurveyOpenAppVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 主键ID
     */
    private Long id;
    /**
     * 应用名称
     */
    private String appName;
    /**
     * AppKey（唯一）
     */
    private String appKey;
    /**
     * AppSecret（加密）
     */
    private String appSecret;
    /**
     * IP 白名单
     */
    private String ipWhitelist;
    /**
     * 每分钟限流
     */
    private Integer rateLimitPerMin;
    /**
     * 0 启用 1 停用 9 删除
     */
    private Integer status;
    /**
     * 过期时间
     */
    private Date expireTime;
    /**
     * 备注
     */
    private String remarks;
}
