package org.dromara.survey.collect.controller.web.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

@Data
public class LinkResultVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private String linkNo;
    private String token;
    private String sign;
    private Date expireTime;
    private String url;
}
