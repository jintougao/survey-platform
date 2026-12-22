package org.dromara.survey.collect.service.dto;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 作答草稿 DTO
 */
@Data
public class AnswerDraftDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private JsonNode answers;
    private Date updateTime;
    private Date expireTime;
}
