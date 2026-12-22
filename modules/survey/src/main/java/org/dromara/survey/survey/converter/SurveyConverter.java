package org.dromara.survey.survey.converter;

import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.survey.support.utils.JsonSupport;
import org.dromara.survey.survey.controller.web.vo.LogicRuleSaveVo;
import org.dromara.survey.survey.controller.web.vo.LogicRuleVo;
import org.dromara.survey.survey.controller.web.vo.MissingTranslationVo;
import org.dromara.survey.survey.controller.web.vo.SurveyPreviewVo;
import org.dromara.survey.survey.controller.web.vo.SurveyTextVo;
import org.dromara.survey.survey.controller.web.vo.VersionQuestionVo;
import org.dromara.survey.survey.controller.web.vo.QuestionSaveResultVo;
import org.dromara.survey.survey.controller.web.vo.QuestionSaveVo;
import org.dromara.survey.survey.controller.web.vo.SurveyCreateResultVo;
import org.dromara.survey.survey.controller.web.vo.SurveyDetailVo;
import org.dromara.survey.survey.controller.web.vo.SurveyPageReqVo;
import org.dromara.survey.survey.controller.web.vo.SurveySaveVo;
import org.dromara.survey.survey.controller.web.vo.SurveyVersionUpdateVo;
import org.dromara.survey.survey.controller.web.vo.SurveyVersionVo;
import org.dromara.survey.survey.controller.web.vo.SurveyVo;
import org.dromara.survey.survey.domain.enums.SurveyStatusEnum;
import org.dromara.survey.survey.domain.enums.VersionStatusEnum;
import org.dromara.survey.survey.service.dto.LogicRuleDto;
import org.dromara.survey.survey.service.dto.LogicRuleSaveDto;
import org.dromara.survey.survey.service.dto.MissingTranslationDto;
import org.dromara.survey.survey.service.dto.SurveyPreviewDto;
import org.dromara.survey.survey.service.dto.SurveyTextDto;
import org.dromara.survey.survey.service.dto.VersionQuestionDto;
import org.dromara.survey.survey.service.dto.QuestionSaveDto;
import org.dromara.survey.survey.service.dto.QuestionSaveResultDto;
import org.dromara.survey.survey.service.dto.SurveyCreateResultDto;
import org.dromara.survey.survey.service.dto.SurveyDetailDto;
import org.dromara.survey.survey.service.dto.SurveyDto;
import org.dromara.survey.survey.service.dto.SurveyQueryDto;
import org.dromara.survey.survey.service.dto.SurveySaveDto;
import org.dromara.survey.survey.service.dto.SurveyVersionDto;
import org.dromara.survey.survey.service.dto.SurveyVersionUpdateDto;

import java.util.List;
import java.util.function.Consumer;

/**
 * 问卷域对象转换器（Vo ↔ Dto）：
 * <ul>
 *     <li>底层字段拷贝由 MapStruct Plus（{@code @AutoMapper} + {@link MapstructUtils}）完成，编译期生成，无反射；</li>
 *     <li>本类只集中处理枚举文案翻译等"非同名同类型"的补充逻辑，避免散落在 Controller / Service。</li>
 * </ul>
 */
public final class SurveyConverter {

    private SurveyConverter() {
    }

    public static SurveyQueryDto toQueryDto(SurveyPageReqVo reqVo) {
        return MapstructUtils.convert(reqVo, SurveyQueryDto.class);
    }

    public static SurveyVo toVo(SurveyDto dto) {
        SurveyVo vo = MapstructUtils.convert(dto, SurveyVo.class);
        if (vo != null) {
            vo.setStatusLabel(SurveyStatusEnum.labelOf(vo.getStatus()));
        }
        return vo;
    }

    public static List<SurveyVo> toVoList(List<SurveyDto> list) {
        List<SurveyVo> voList = MapstructUtils.convert(list, SurveyVo.class);
        fill(voList, vo -> vo.setStatusLabel(SurveyStatusEnum.labelOf(vo.getStatus())));
        return voList;
    }

    public static SurveyVersionVo toVersionVo(SurveyVersionDto dto) {
        SurveyVersionVo vo = MapstructUtils.convert(dto, SurveyVersionVo.class);
        if (vo != null) {
            vo.setStatusLabel(VersionStatusEnum.labelOf(vo.getStatus()));
        }
        return vo;
    }

    public static List<SurveyVersionVo> toVersionVoList(List<SurveyVersionDto> list) {
        List<SurveyVersionVo> voList = MapstructUtils.convert(list, SurveyVersionVo.class);
        fill(voList, vo -> vo.setStatusLabel(VersionStatusEnum.labelOf(vo.getStatus())));
        return voList;
    }

    public static SurveyDetailVo toDetailVo(SurveyDetailDto dto) {
        SurveyDetailVo vo = MapstructUtils.convert(dto, SurveyDetailVo.class);
        if (vo != null) {
            vo.setStatusLabel(SurveyStatusEnum.labelOf(vo.getStatus()));
            vo.setActiveVersion(toVersionVo(dto.getActiveVersion()));
        }
        return vo;
    }

    // ---------- 写入链路 VO → DTO ----------

    public static SurveySaveDto toSaveDto(SurveySaveVo vo) {
        return MapstructUtils.convert(vo, SurveySaveDto.class);
    }

    public static SurveyVersionUpdateDto toVersionUpdateDto(SurveyVersionUpdateVo vo) {
        return MapstructUtils.convert(vo, SurveyVersionUpdateDto.class);
    }

    public static QuestionSaveDto toQuestionSaveDto(QuestionSaveVo vo) {
        return MapstructUtils.convert(vo, QuestionSaveDto.class);
    }

    public static List<LogicRuleSaveDto> toLogicRuleSaveDtoList(List<LogicRuleSaveVo> list) {
        return MapstructUtils.convert(list, LogicRuleSaveDto.class);
    }

    // ---------- 写入链路 DTO → 结果 VO ----------

    public static SurveyCreateResultVo toCreateResultVo(SurveyCreateResultDto dto) {
        SurveyCreateResultVo vo = new SurveyCreateResultVo();
        if (dto != null) {
            vo.setSurveyId(dto.getSurveyId());
            vo.setVersionId(dto.getVersionId());
            vo.setVersionNo(dto.getVersionNo());
        }
        return vo;
    }

    public static QuestionSaveResultVo toQuestionSaveResultVo(QuestionSaveResultDto dto) {
        QuestionSaveResultVo vo = new QuestionSaveResultVo();
        if (dto != null) {
            vo.setRelationId(dto.getRelationId());
            vo.setQuestionId(dto.getQuestionId());
            vo.setQuestionNo(dto.getQuestionNo());
        }
        return vo;
    }

    public static LogicRuleVo toLogicRuleVo(LogicRuleDto dto) {
        LogicRuleVo vo = new LogicRuleVo();
        if (dto == null) {
            return vo;
        }
        vo.setId(dto.getId());
        vo.setSurveyId(dto.getSurveyId());
        vo.setVersionId(dto.getVersionId());
        vo.setVersionNo(dto.getVersionNo());
        vo.setRuleType(dto.getRuleType());
        vo.setRuleName(dto.getRuleName());
        vo.setSrcQuestionId(dto.getSrcQuestionId());
        vo.setSrcQuestionNo(dto.getSrcQuestionNo());
        vo.setSrcOptionKeys(JsonSupport.toStringList(dto.getSrcOptionKeys()));
        vo.setTargetQuestionId(dto.getTargetQuestionId());
        vo.setTargetQuestionNo(dto.getTargetQuestionNo());
        vo.setJumpEndFlag(dto.getJumpEndFlag());
        vo.setCreateTime(dto.getCreateTime());
        vo.setUpdateTime(dto.getUpdateTime());
        return vo;
    }

    public static List<LogicRuleVo> toLogicRuleVoList(List<LogicRuleDto> list) {
        return list == null ? List.of() : list.stream().map(SurveyConverter::toLogicRuleVo).toList();
    }

    // ---------- 多语言文本 / 预览 ----------

    public static List<SurveyTextVo> toTextVoList(List<SurveyTextDto> list) {
        return MapstructUtils.convert(list, SurveyTextVo.class);
    }

    public static List<SurveyTextDto> toTextDtoList(List<SurveyTextVo> list) {
        return MapstructUtils.convert(list, SurveyTextDto.class);
    }

    public static List<MissingTranslationVo> toMissingVoList(List<MissingTranslationDto> list) {
        List<MissingTranslationVo> result = new java.util.ArrayList<>();
        if (list == null) {
            return result;
        }
        for (MissingTranslationDto dto : list) {
            MissingTranslationVo vo = new MissingTranslationVo();
            vo.setQuestionId(dto.getQuestionId());
            vo.setQuestionNo(dto.getQuestionNo());
            vo.setQuestionTitle(dto.getQuestionTitle());
            vo.setField(dto.getField());
            vo.setOptionKey(dto.getOptionKey());
            vo.setLang(dto.getLang());
            result.add(vo);
        }
        return result;
    }

    public static SurveyPreviewVo toPreviewVo(SurveyPreviewDto dto) {
        SurveyPreviewVo vo = new SurveyPreviewVo();
        if (dto == null) {
            return vo;
        }
        vo.setVersion(toVersionVo(dto.getVersion()));
        vo.setQuestions(MapstructUtils.convert(dto.getQuestions(), VersionQuestionVo.class));
        vo.setLogicRules(toLogicRuleVoList(dto.getLogicRules()));
        return vo;
    }

    private static <T> void fill(List<T> list, Consumer<T> consumer) {
        if (list != null) {
            list.forEach(consumer);
        }
    }
}
