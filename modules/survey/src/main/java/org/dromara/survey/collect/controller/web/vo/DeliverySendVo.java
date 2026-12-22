package org.dromara.survey.collect.controller.web.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Data
public class DeliverySendVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private String channelCode;
    private List<String> phones;
    private List<Long> userIds;
    private String content;
}
