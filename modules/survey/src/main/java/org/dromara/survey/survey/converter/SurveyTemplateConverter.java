package org.dromara.survey.survey.converter;

import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.survey.survey.domain.vo.SurveyTemplateDetailVo;
import org.dromara.survey.survey.domain.vo.SurveyTemplateVersionCreateVo;
import org.dromara.survey.survey.domain.vo.SurveyTemplateVersionDetailVo;
import org.dromara.survey.survey.domain.vo.SurveyTemplateVersionQuestionVo;
import org.dromara.survey.survey.domain.vo.SurveyTemplateVersionVo;
import org.dromara.survey.survey.domain.dto.LogicRuleDto;
import org.dromara.survey.survey.domain.dto.SurveyTemplateDto;
import org.dromara.survey.survey.domain.dto.SurveyTemplateVersionCreateDto;
import org.dromara.survey.survey.domain.dto.SurveyTemplateVersionDto;
import org.dromara.survey.survey.domain.dto.SurveyTemplateVersionQuestionDto;

import java.util.List;

/**
 * 问卷模板域对象转换器（VO ↔ DTO）
 */
public final class SurveyTemplateConverter {

    /**
     * 私有构造，工具类禁止实例化
     */
    private SurveyTemplateConverter() {
    }

    /**
     * 模板版本设置 VO 转 DTO
     */
    public static SurveyTemplateVersionDto toVersionSettingsDto(SurveyTemplateVersionVo vo) {
        return vo == null ? null : MapstructUtils.convert(vo, SurveyTemplateVersionDto.class);
    }

    /**
     * 模板另存新版本入参 VO 转 DTO
     */
    public static SurveyTemplateVersionCreateDto toCreateDto(SurveyTemplateVersionCreateVo vo) {
        return vo == null ? null : MapstructUtils.convert(vo, SurveyTemplateVersionCreateDto.class);
    }

    /**
     * 组装模板版本详情 VO（版本设置 + 题目列表）
     */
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

    /**
     * 组装模板详情 VO（模板基础信息 + 当前版本 + 题目 + 逻辑规则）
     */
    public static SurveyTemplateDetailVo toTemplateDetailVo(SurveyTemplateDto template,
                                                             SurveyTemplateVersionDto version,
                                                             List<SurveyTemplateVersionQuestionDto> questions,
                                                             List<LogicRuleDto> logicRules) {
        if (template == null) {
            return null;
        }
        SurveyTemplateDetailVo vo = MapstructUtils.convert(template, SurveyTemplateDetailVo.class);
        if (vo != null) {
            vo.setVersion(version == null ? null : MapstructUtils.convert(version, SurveyTemplateVersionVo.class));
            vo.setQuestions(MapstructUtils.convert(questions, SurveyTemplateVersionQuestionVo.class));
            vo.setLogicRules(SurveyConverter.toLogicRuleVoList(logicRules));
        }
        return vo;
    }
}
