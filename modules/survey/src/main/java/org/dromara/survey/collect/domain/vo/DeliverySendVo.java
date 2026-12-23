package org.dromara.survey.collect.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Data
public class DeliverySendVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 发送渠道编码
     */
    private String channelCode;
    /**
     * 手机号列表
     */
    private List<String> phones;
    /**
     * 站内用户ID列表
     */
    private List<Long> userIds;
    /**
     * 发送内容
     */
    private String content;
}
