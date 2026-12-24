package org.dromara.survey.survey.converter;

import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.survey.support.utils.JsonSupport;
import org.dromara.survey.survey.domain.vo.LogicRuleSaveVo;
import org.dromara.survey.survey.domain.vo.LogicRuleVo;
import org.dromara.survey.survey.domain.vo.MissingTranslationVo;
import org.dromara.survey.survey.domain.vo.QuestionBatchSaveResultVo;
import org.dromara.survey.survey.domain.vo.QuestionBatchSaveVo;
import org.dromara.survey.survey.domain.vo.SurveyPreviewVo;
import org.dromara.survey.survey.domain.vo.SurveyTextVo;
import org.dromara.survey.survey.domain.vo.VersionQuestionVo;
import org.dromara.survey.survey.domain.vo.QuestionSaveResultVo;
import org.dromara.survey.survey.domain.vo.QuestionSaveVo;
import org.dromara.survey.survey.domain.vo.SurveyCreateResultVo;
import org.dromara.survey.survey.domain.vo.SurveyDeleteResultVo;
import org.dromara.survey.survey.domain.vo.SurveyDesignSaveVo;
import org.dromara.survey.survey.domain.vo.SurveyDetailStatisticsVo;
import org.dromara.survey.survey.domain.vo.SurveyDetailVo;
import org.dromara.survey.survey.domain.vo.SurveyPageReqVo;
import org.dromara.survey.survey.domain.vo.SurveySaveVo;
import org.dromara.survey.survey.domain.vo.SurveyVersionHistoryVo;
import org.dromara.survey.survey.domain.vo.SurveyVersionUpdateVo;
import org.dromara.survey.survey.domain.vo.SurveyVersionVo;
import org.dromara.survey.survey.domain.vo.SurveyVo;
import org.dromara.survey.survey.domain.enums.SurveyStatusEnum;
import org.dromara.survey.survey.domain.enums.VersionStatusEnum;
import org.dromara.survey.survey.domain.dto.LogicRuleDto;
import org.dromara.survey.survey.domain.dto.LogicRuleSaveDto;
import org.dromara.survey.survey.domain.dto.MissingTranslationDto;
import org.dromara.survey.survey.domain.dto.QuestionBatchSaveDto;
import org.dromara.survey.survey.domain.dto.QuestionBatchSaveResultDto;
import org.dromara.survey.survey.domain.dto.SurveyPreviewDto;
import org.dromara.survey.survey.domain.dto.SurveyTextDto;
import org.dromara.survey.survey.domain.dto.QuestionSaveDto;
import org.dromara.survey.survey.domain.dto.QuestionSaveResultDto;
import org.dromara.survey.survey.domain.dto.SurveyCreateResultDto;
import org.dromara.survey.survey.domain.dto.SurveyDeleteResultDto;
import org.dromara.survey.survey.domain.dto.SurveyDesignSaveDto;
import org.dromara.survey.survey.domain.dto.SurveyDetailStatisticsDto;
import org.dromara.survey.survey.domain.dto.SurveyDetailDto;
import org.dromara.survey.survey.domain.dto.SurveyDto;
import org.dromara.survey.survey.domain.dto.SurveyQueryDto;
import org.dromara.survey.survey.domain.dto.SurveySaveDto;
import org.dromara.survey.survey.domain.dto.SurveyVersionDto;
import org.dromara.survey.survey.domain.dto.SurveyVersionHistoryDto;
import org.dromara.survey.survey.domain.dto.SurveyVersionUpdateDto;
import org.springframework.beans.BeanUtils;

import java.util.ArrayList;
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

    /**
     * 私有构造，工具类禁止实例化
     */
    private SurveyConverter() {
    }

    /**
     * 问卷分页查询入参 VO 转 DTO
     */
    public static SurveyQueryDto toQueryDto(SurveyPageReqVo reqVo) {
        return MapstructUtils.convert(reqVo, SurveyQueryDto.class);
    }

    /**
     * 问卷删除结果 DTO 转 VO
     */
    public static SurveyDeleteResultVo toDeleteResultVo(SurveyDeleteResultDto dto) {
        SurveyDeleteResultVo vo = new SurveyDeleteResultVo();
        if (dto != null) {
            vo.setSuccess(dto.getSuccess());
            vo.setAnswerCount(dto.getAnswerCount());
            vo.setMessage(dto.getMessage());
        }
        return vo;
    }

    /**
     * 问卷 DTO 转 VO，补充状态中文文案
     */
    public static SurveyVo toVo(SurveyDto dto) {
        SurveyVo vo = MapstructUtils.convert(dto, SurveyVo.class);
        if (vo != null) {
            vo.setStatusLabel(SurveyStatusEnum.labelOf(vo.getStatus()));
        }
        return vo;
    }

    /**
     * 问卷 DTO 列表转 VO 列表，补充状态中文文案
     */
    public static List<SurveyVo> toVoList(List<SurveyDto> list) {
        List<SurveyVo> voList = MapstructUtils.convert(list, SurveyVo.class);
        fill(voList, vo -> vo.setStatusLabel(SurveyStatusEnum.labelOf(vo.getStatus())));
        return voList;
    }

    /**
     * 问卷版本 DTO 转 VO，补充版本状态中文文案
     */
    public static SurveyVersionVo toVersionVo(SurveyVersionDto dto) {
        SurveyVersionVo vo = MapstructUtils.convert(dto, SurveyVersionVo.class);
        if (vo != null) {
            vo.setStatusLabel(VersionStatusEnum.labelOf(vo.getStatus()));
        }
        return vo;
    }

    /**
     * 问卷版本 DTO 列表转 VO 列表，补充版本状态中文文案
     */
    public static List<SurveyVersionVo> toVersionVoList(List<SurveyVersionDto> list) {
        List<SurveyVersionVo> voList = MapstructUtils.convert(list, SurveyVersionVo.class);
        fill(voList, vo -> vo.setStatusLabel(VersionStatusEnum.labelOf(vo.getStatus())));
        return voList;
    }

    /**
     * 问卷版本历史 DTO 列表转 VO 列表（展开版本设置并补充审批/题目/规则信息）
     */
    public static List<SurveyVersionHistoryVo> toVersionHistoryVoList(List<SurveyVersionHistoryDto> list) {
        List<SurveyVersionHistoryVo> result = new ArrayList<>();
        if (list == null) {
            return result;
        }
        for (SurveyVersionHistoryDto dto : list) {
            SurveyVersionHistoryVo vo = new SurveyVersionHistoryVo();
            SurveyVersionVo versionVo = toVersionVo(dto.getVersion());
            if (versionVo != null) {
                BeanUtils.copyProperties(versionVo, vo);
            }
            vo.setCurrent(dto.getCurrent());
            vo.setApproverName(dto.getApproverName());
            vo.setApproveTime(dto.getApproveTime());
            vo.setSurveyType(dto.getSurveyType());
            vo.setQuestions(MapstructUtils.convert(dto.getQuestions(), VersionQuestionVo.class));
            vo.setLogicRules(toLogicRuleVoList(dto.getLogicRules()));
            result.add(vo);
        }
        return result;
    }

    /**
     * 问卷详情 DTO 转 VO（含生效版本、查看版本、题目与逻辑规则）
     */
    public static SurveyDetailVo toDetailVo(SurveyDetailDto dto) {
        SurveyDetailVo vo = MapstructUtils.convert(dto, SurveyDetailVo.class);
        if (vo != null) {
            vo.setStatusLabel(SurveyStatusEnum.labelOf(vo.getStatus()));
            vo.setActiveVersion(toVersionVo(dto.getActiveVersion()));
            vo.setVersion(toVersionVo(dto.getVersion()));
            vo.setQuestions(MapstructUtils.convert(dto.getQuestions(), VersionQuestionVo.class));
            vo.setLogicRules(toLogicRuleVoList(dto.getLogicRules()));
        }
        return vo;
    }

    // ---------- 写入链路 VO → DTO ----------

    /**
     * 问卷保存入参 VO 转 DTO
     */
    public static SurveySaveDto toSaveDto(SurveySaveVo vo) {
        return MapstructUtils.convert(vo, SurveySaveDto.class);
    }

    /**
     * 版本设置修改入参 VO 转 DTO
     */
    public static SurveyVersionUpdateDto toVersionUpdateDto(SurveyVersionUpdateVo vo) {
        return MapstructUtils.convert(vo, SurveyVersionUpdateDto.class);
    }

    /**
     * 题目保存入参 VO 转 DTO
     */
    public static QuestionSaveDto toQuestionSaveDto(QuestionSaveVo vo) {
        return MapstructUtils.convert(vo, QuestionSaveDto.class);
    }

    /**
     * 逻辑规则保存入参 VO 列表转 DTO 列表
     */
    public static List<LogicRuleSaveDto> toLogicRuleSaveDtoList(List<LogicRuleSaveVo> list) {
        return MapstructUtils.convert(list, LogicRuleSaveDto.class);
    }

    public static QuestionBatchSaveDto toQuestionBatchSaveDto(QuestionBatchSaveVo vo) {
        return MapstructUtils.convert(vo, QuestionBatchSaveDto.class);
    }

    // ---------- 写入链路 DTO → 结果 VO ----------

    /**
     * 新建问卷结果 DTO 转 VO
     */
    public static SurveyCreateResultVo toCreateResultVo(SurveyCreateResultDto dto) {
        SurveyCreateResultVo vo = new SurveyCreateResultVo();
        if (dto != null) {
            vo.setSurveyId(dto.getSurveyId());
            vo.setVersionId(dto.getVersionId());
            vo.setVersionNo(dto.getVersionNo());
            vo.setSuccess(dto.getSuccess());
            vo.setMessage(dto.getMessage());
            vo.setQuestionCount(dto.getQuestionCount());
            vo.setSourceTemplateId(dto.getSourceTemplateId());
            vo.setSourceTemplateVersionNo(dto.getSourceTemplateVersionNo());
            vo.setApproval(dto.getApproval() == null ? null : ApprovalConverter.toResultVo(dto.getApproval()));
        }
        return vo;
    }

    /**
     * 问卷设计保存入参 VO 转 DTO
     */
    public static SurveyDesignSaveDto toDesignSaveDto(SurveyDesignSaveVo vo) {
        SurveyDesignSaveDto dto = new SurveyDesignSaveDto();
        if (vo == null) {
            return dto;
        }
        dto.setVersion(toVersionUpdateDto(vo.getVersion()));
        dto.setQuestions(MapstructUtils.convert(vo.getQuestions(), QuestionSaveDto.class));
        dto.setLogicRules(toLogicRuleSaveDtoList(vo.getLogicRules()));
        dto.setTexts(toTextDtoList(vo.getTexts()));
        dto.setPublish(vo.getPublish());
        dto.setSubmitNote(vo.getSubmitNote());
        return dto;
    }

    /**
     * 题目保存结果 DTO 转 VO
     */
    public static QuestionSaveResultVo toQuestionSaveResultVo(QuestionSaveResultDto dto) {
        QuestionSaveResultVo vo = new QuestionSaveResultVo();
        if (dto != null) {
            vo.setRelationId(dto.getRelationId());
            vo.setQuestionId(dto.getQuestionId());
            vo.setQuestionNo(dto.getQuestionNo());
        }
        return vo;
    }

    public static QuestionBatchSaveResultVo toQuestionBatchSaveResultVo(QuestionBatchSaveResultDto dto) {
        QuestionBatchSaveResultVo vo = new QuestionBatchSaveResultVo();
        if (dto == null) {
            return vo;
        }
        List<QuestionSaveResultVo> questions = new ArrayList<>();
        if (dto.getQuestions() != null) {
            for (QuestionSaveResultDto item : dto.getQuestions()) {
                questions.add(toQuestionSaveResultVo(item));
            }
        }
        vo.setQuestions(questions);
        vo.setLogicRuleCount(dto.getLogicRuleCount());
        return vo;
    }

    /**
     * 逻辑规则 DTO 转 VO（选项键 JSON 转为列表）
     */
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

    /**
     * 逻辑规则 DTO 列表转 VO 列表
     */
    public static List<LogicRuleVo> toLogicRuleVoList(List<LogicRuleDto> list) {
        return list == null ? List.of() : list.stream().map(SurveyConverter::toLogicRuleVo).toList();
    }

    // ---------- 多语言文本 / 预览 ----------

    /**
     * 多语言文本 DTO 列表转 VO 列表
     */
    public static List<SurveyTextVo> toTextVoList(List<SurveyTextDto> list) {
        return MapstructUtils.convert(list, SurveyTextVo.class);
    }

    /**
     * 多语言文本 VO 列表转 DTO 列表
     */
    public static List<SurveyTextDto> toTextDtoList(List<SurveyTextVo> list) {
        return MapstructUtils.convert(list, SurveyTextDto.class);
    }

    /**
     * 缺失译文明细 DTO 列表转 VO 列表
     */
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

    /**
     * 版本预览 DTO 转 VO
     */
    public static SurveyPreviewVo toPreviewVo(SurveyPreviewDto dto) {
        SurveyPreviewVo vo = new SurveyPreviewVo();
        if (dto == null) {
            return vo;
        }
        vo.setSurvey(toVo(dto.getSurvey()));
        vo.setVersion(toVersionVo(dto.getVersion()));
        vo.setQuestions(MapstructUtils.convert(dto.getQuestions(), VersionQuestionVo.class));
        vo.setLogicRules(toLogicRuleVoList(dto.getLogicRules()));
        vo.setTexts(dto.getTexts() == null ? null : toTextVoList(dto.getTexts()));
        vo.setStatistics(toDetailStatisticsVo(dto.getStatistics()));
        return vo;
    }

    /**
     * 版本详情统计 DTO 转 VO
     */
    public static SurveyDetailStatisticsVo toDetailStatisticsVo(SurveyDetailStatisticsDto dto) {
        SurveyDetailStatisticsVo vo = new SurveyDetailStatisticsVo();
        if (dto == null) {
            return vo;
        }
        vo.setQuestionCount(dto.getQuestionCount());
        vo.setRequiredQuestionCount(dto.getRequiredQuestionCount());
        vo.setQuestionTypeCount(dto.getQuestionTypeCount());
        vo.setLogicRuleCount(dto.getLogicRuleCount());
        vo.setEnabledLanguageCount(dto.getEnabledLanguageCount());
        return vo;
    }

    /**
     * 对列表中的每个元素执行指定回调
     */
    private static <T> void fill(List<T> list, Consumer<T> consumer) {
        if (list != null) {
            list.forEach(consumer);
        }
    }
}
