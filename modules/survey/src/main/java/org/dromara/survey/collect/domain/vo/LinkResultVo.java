package org.dromara.survey.collect.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.survey.collect.domain.dto.LinkResultDto;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

@Data
@AutoMapper(target = LinkResultDto.class)
public class LinkResultVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 链接ID
     */
    private Long id;
    /**
     * 链接编号（入口码）
     */
    private String linkNo;
    /**
     * 访问令牌
     */
    private String token;
    /**
     * 签名（HMAC）
     */
    private String sign;
    /**
     * 链接过期时间
     */
    private Date expireTime;
    /**
     * 完整访问地址
     */
    private String url;
}
