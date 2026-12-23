package org.dromara.survey.collect.domain.vo;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

@Data
public class DraftSaveVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 草稿作答内容 JSON
     */
    private JsonNode answers;
}
