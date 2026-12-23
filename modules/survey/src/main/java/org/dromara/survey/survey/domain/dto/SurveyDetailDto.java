package org.dromara.survey.survey.domain.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.util.List;

/**
 * 问卷详情 DTO（问卷基本信息 + 当前生效版本 + 查看版本题目/逻辑规则）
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

    /**
     * 本次查看版本（query versionId 指定；缺省取生效版本，否则取最新版本）
     */
    private SurveyVersionDto version;

    /**
     * 本次查看版本题目（版本详情同源）
     */
    private List<VersionQuestionDto> questions;

    /**
     * 本次查看版本逻辑规则
     */
    private List<LogicRuleDto> logicRules;
}
