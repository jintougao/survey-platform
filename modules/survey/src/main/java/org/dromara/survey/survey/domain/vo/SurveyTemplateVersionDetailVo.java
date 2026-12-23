package org.dromara.survey.survey.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.survey.domain.dto.SurveyTemplateVersionDto;

import java.io.Serial;
import java.util.List;

/**
 * 模板版本详情 VO（版本设置 + 题目列表 + layoutJson）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = SurveyTemplateVersionDto.class, reverseConvertGenerate = false)
public class SurveyTemplateVersionDetailVo extends SurveyTemplateVersionVo {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 模板版本题目列表
     */
    private List<SurveyTemplateVersionQuestionVo> questions;

    /**
     * 模板版本逻辑规则列表
     */
    private List<LogicRuleVo> logicRules;
}
