package org.dromara.survey.collect.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.collect.domain.dto.SurveyContactDto;

/**
 * SurveyContact VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyContactDto.class)
public class SurveyContactVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long id;
    private String name;
    private String phone;
    private Long groupId;
    private Integer source;
    private Long patientId;
    private String customFields;
    private String remark;
    private Integer status;
}
