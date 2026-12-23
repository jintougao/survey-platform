package org.dromara.survey.survey.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.survey.domain.dto.SurveyTemplateDto;

import java.io.Serial;
import java.util.List;

/**
 * 问卷模板详情 VO（模板基础信息 + 当前启用版本 + 题目 + 逻辑规则）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = SurveyTemplateDto.class)
public class SurveyTemplateDetailVo extends SurveyTemplateVo {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 当前查看版本（优先 activeVersionId；无启用版本时取最新未删除版本）
     */
    private SurveyTemplateVersionVo version;

    /**
     * 当前版本题目列表（含题目库内容与卷内配置）
     */
    private List<SurveyTemplateVersionQuestionVo> questions;

    /**
     * 当前版本逻辑规则列表
     */
    private List<LogicRuleVo> logicRules;
}
