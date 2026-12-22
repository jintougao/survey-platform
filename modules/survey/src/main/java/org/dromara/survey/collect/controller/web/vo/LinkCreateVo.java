package org.dromara.survey.collect.controller.web.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

@Data
public class LinkCreateVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Integer linkType;
    private String channelCode;
    private Date expireTime;
    private String accessControl;
    private Integer lang;
}
