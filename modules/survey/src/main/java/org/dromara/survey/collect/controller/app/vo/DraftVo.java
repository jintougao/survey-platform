package org.dromara.survey.collect.controller.app.vo;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

@Data
public class DraftVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private JsonNode answers;
    private Date updateTime;
    private Date expireTime;
}
