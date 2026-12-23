package org.dromara.survey.survey.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import io.github.linpeilie.annotations.AutoMapping;
import io.github.linpeilie.annotations.ReverseAutoMapping;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.survey.domain.dto.SurveyDetailDto;

import java.io.Serial;
import java.util.List;

/**
 * 问卷详情 VO（问卷基本信息 + 当前生效版本 + 查看版本题目/逻辑规则）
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

    /**
     * 本次查看版本（query versionId 指定；缺省取生效版本，否则取最新版本）
     */
    private SurveyVersionVo version;

    /**
     * 本次查看版本题目（版本详情同源；含停用题）
     */
    private List<VersionQuestionVo> questions;

    /**
     * 本次查看版本逻辑规则（由 Converter 手工转换，跳过自动映射）
     */
    @AutoMapping(target = "logicRules", ignore = true)
    @ReverseAutoMapping(target = "logicRules", ignore = true)
    private List<LogicRuleVo> logicRules;
}
