package org.dromara.survey.collect.domain.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 投放链接结果 DTO
 */
@Data
public class LinkResultDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /** 链接ID */
    private Long id;
    /** 链接编号（入口码） */
    private String linkNo;
    /** 访问令牌 */
    private String token;
    /** 签名（HMAC） */
    private String sign;
    /** 链接过期时间 */
    private Date expireTime;
    /** 完整访问地址 */
    private String url;
}
