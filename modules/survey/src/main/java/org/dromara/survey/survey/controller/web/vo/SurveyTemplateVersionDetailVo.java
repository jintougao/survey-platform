package org.dromara.survey.survey.controller.web.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.survey.service.dto.SurveyTemplateVersionDto;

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

    private List<SurveyTemplateVersionQuestionVo> questions;
}
