package org.dromara.survey.survey.controller.web.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.survey.service.dto.SurveyDetailDto;

import java.io.Serial;

/**
 * 问卷详情 VO（问卷基本信息 + 当前生效版本）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = SurveyDetailDto.class)
public class SurveyDetailVo extends SurveyVo {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 当前生效版本摘要（activeVersionId 为空时为 null）
     */
    private SurveyVersionVo activeVersion;
}
