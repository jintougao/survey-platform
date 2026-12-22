package org.dromara.survey.survey.converter;

import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.survey.survey.controller.web.vo.SurveyTemplateVersionCreateVo;
import org.dromara.survey.survey.controller.web.vo.SurveyTemplateVersionDetailVo;
import org.dromara.survey.survey.controller.web.vo.SurveyTemplateVersionQuestionVo;
import org.dromara.survey.survey.controller.web.vo.SurveyTemplateVersionVo;
import org.dromara.survey.survey.service.dto.SurveyTemplateVersionCreateDto;
import org.dromara.survey.survey.service.dto.SurveyTemplateVersionDto;
import org.dromara.survey.survey.service.dto.SurveyTemplateVersionQuestionDto;

import java.util.List;

/**
 * 问卷模板域对象转换器（VO ↔ DTO）
 */
public final class SurveyTemplateConverter {

    private SurveyTemplateConverter() {
    }

    public static SurveyTemplateVersionDto toVersionSettingsDto(SurveyTemplateVersionVo vo) {
        return vo == null ? null : MapstructUtils.convert(vo, SurveyTemplateVersionDto.class);
    }

    public static SurveyTemplateVersionCreateDto toCreateDto(SurveyTemplateVersionCreateVo vo) {
        return vo == null ? null : MapstructUtils.convert(vo, SurveyTemplateVersionCreateDto.class);
    }

    public static SurveyTemplateVersionDetailVo toDetailVo(SurveyTemplateVersionDto version,
                                                           List<SurveyTemplateVersionQuestionDto> questions) {
        if (version == null) {
            return null;
        }
        SurveyTemplateVersionDetailVo vo = MapstructUtils.convert(version, SurveyTemplateVersionDetailVo.class);
        if (vo != null) {
            vo.setQuestions(MapstructUtils.convert(questions, SurveyTemplateVersionQuestionVo.class));
        }
        return vo;
    }
}
