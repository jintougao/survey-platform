package org.dromara.survey.collect.service.dto;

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
    private Long id;
    private String linkNo;
    private String token;
    private String sign;
    private Date expireTime;
    private String url;
}
