package org.dromara.survey.collect.service.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 投放链接生成 DTO
 */
@Data
public class LinkCreateDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Integer linkType;
    private String channelCode;
    private Date expireTime;
    private String accessControl;
    private Integer lang;
}
