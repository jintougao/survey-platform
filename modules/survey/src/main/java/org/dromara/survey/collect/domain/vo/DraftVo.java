package org.dromara.survey.collect.domain.vo;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

@Data
public class DraftVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 草稿作答内容 JSON
     */
    private JsonNode answers;
    /**
     * 草稿最近保存时间
     */
    private Date updateTime;
    /**
     * 草稿过期时间
     */
    private Date expireTime;
}
