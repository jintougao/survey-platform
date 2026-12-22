package org.dromara.survey.survey.service.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 问卷详情 DTO（问卷基本信息 + 当前生效版本）
 * <p>{@code @AutoMapper(target = SurveyDto.class)} 生成 SurveyDto → SurveyDetailDto 转换，
 * 供 Service 从基础 DTO 组装详情 DTO 使用。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = SurveyDto.class)
public class SurveyDetailDto extends SurveyDto {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 当前生效版本（activeVersionId 为空时为 null）
     */
    private SurveyVersionDto activeVersion;
}
