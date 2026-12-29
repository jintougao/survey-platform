package org.dromara.survey.collect.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.survey.collect.domain.dto.LinkCreateDto;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

@Data
@AutoMapper(target = LinkCreateDto.class)
public class LinkCreateVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 链接类型：1移动端 2电脑端 3嵌入 4系统对接 5匿名签名短链
     */
    private Integer linkType;
    /**
     * 投放渠道编码
     */
    private String channelCode;
    /**
     * 链接过期时间
     */
    private Date expireTime;
    /**
     * 访问控制 JSON（IP 白名单、口令等）
     */
    private String accessControl;
    /**
     * 默认语言编码
     */
    private Integer lang;
}
