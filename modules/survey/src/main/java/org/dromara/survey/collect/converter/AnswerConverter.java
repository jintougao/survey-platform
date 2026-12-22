package org.dromara.survey.collect.converter;

import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.survey.collect.controller.app.vo.AnswerItemVo;
import org.dromara.survey.collect.controller.app.vo.AnswerSubmitResultVo;
import org.dromara.survey.collect.controller.app.vo.AnswerSubmitVo;
import org.dromara.survey.collect.controller.app.vo.AnswerVo;
import org.dromara.survey.collect.controller.app.vo.AppSurveyDetailVo;
import org.dromara.survey.collect.controller.app.vo.DraftSaveVo;
import org.dromara.survey.collect.controller.app.vo.DraftVo;
import org.dromara.survey.collect.controller.app.vo.SurveyEntryVo;
import org.dromara.survey.collect.controller.app.vo.TextsVo;
import org.dromara.survey.collect.controller.web.vo.AnswerDetailVo;
import org.dromara.survey.collect.controller.web.vo.AnswerExportVo;
import org.dromara.survey.collect.controller.web.vo.AnswerMetricsVo;
import org.dromara.survey.collect.controller.web.vo.AnswerPageReqVo;
import org.dromara.survey.collect.controller.web.vo.AnswerRenderItemVo;
import org.dromara.survey.collect.controller.web.vo.PoolStatsVo;
import org.dromara.survey.collect.service.dto.AnswerDetailDto;
import org.dromara.survey.collect.service.dto.AnswerDraftDto;
import org.dromara.survey.collect.service.dto.AnswerExportDto;
import org.dromara.survey.collect.service.dto.AnswerItemDto;
import org.dromara.survey.collect.service.dto.AnswerMetricsDto;
import org.dromara.survey.collect.service.dto.AnswerQueryDto;
import org.dromara.survey.collect.service.dto.AnswerRenderItemDto;
import org.dromara.survey.collect.service.dto.AnswerSubmitDto;
import org.dromara.survey.collect.service.dto.AnswerSubmitResultDto;
import org.dromara.survey.collect.service.dto.AppSurveyDetailDto;
import org.dromara.survey.collect.service.dto.PoolStatsDto;
import org.dromara.survey.collect.service.dto.SurveyAnswerDto;
import org.dromara.survey.collect.service.dto.SurveyEntryDto;
import org.dromara.survey.survey.converter.SurveyConverter;
import org.dromara.survey.survey.controller.web.vo.SurveyTextVo;
import org.dromara.survey.survey.controller.web.vo.VersionQuestionVo;
import org.dromara.survey.survey.service.dto.SurveyTextDto;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 作答与回收域对象转换器（Vo ↔ Dto）
 */
public final class AnswerConverter {

    private AnswerConverter() {
    }

    public static SurveyEntryVo toEntryVo(SurveyEntryDto dto) {
        SurveyEntryVo vo = new SurveyEntryVo();
        if (dto == null) {
            return vo;
        }
        vo.setSurveyId(dto.getSurveyId());
        vo.setVersionId(dto.getVersionId());
        vo.setTitle(dto.getTitle());
        vo.setDescription(dto.getDescription());
        vo.setCoverImage(dto.getCoverImage());
        vo.setAnonymityLevel(dto.getAnonymityLevel());
        vo.setEntryStatus(dto.getEntryStatus());
        vo.setEntryStatusLabel(dto.getEntryStatusLabel());
        vo.setRemainingDays(dto.getRemainingDays());
        return vo;
    }

    public static AppSurveyDetailVo toAppDetailVo(AppSurveyDetailDto dto) {
        AppSurveyDetailVo vo = new AppSurveyDetailVo();
        if (dto == null) {
            return vo;
        }
        vo.setSurveyId(dto.getSurveyId());
        vo.setVersionId(dto.getVersionId());
        vo.setVersionNo(dto.getVersionNo());
        vo.setTitle(dto.getTitle());
        vo.setDescription(dto.getDescription());
        vo.setCoverImage(dto.getCoverImage());
        vo.setAnonymous(dto.getAnonymous());
        vo.setAnonymityLevel(dto.getAnonymityLevel());
        vo.setLimitScope(dto.getLimitScope());
        vo.setAnswerMode(dto.getAnswerMode());
        vo.setAllowDraft(dto.getAllowDraft());
        vo.setAllowViewAfterSubmit(dto.getAllowViewAfterSubmit());
        vo.setAfterSubmitMode(dto.getAfterSubmitMode());
        vo.setThanksText(dto.getThanksText());
        vo.setRedirectUrl(dto.getRedirectUrl());
        vo.setRedirectText(dto.getRedirectText());
        vo.setRedirectDelaySeconds(dto.getRedirectDelaySeconds());
        vo.setMinDurationSeconds(dto.getMinDurationSeconds());
        vo.setDefaultLang(dto.getDefaultLang());
        vo.setSupportedLangs(dto.getSupportedLangs());
        vo.setCurrentLang(dto.getCurrentLang());
        vo.setLayoutJson(dto.getLayoutJson());
        vo.setQuestions(MapstructUtils.convert(dto.getQuestions(), VersionQuestionVo.class));
        vo.setLogicRules(SurveyConverter.toLogicRuleVoList(dto.getLogicRules()));
        vo.setTextsPartial(dto.getTextsPartial());
        if (dto.getTexts() != null) {
            Map<Integer, List<SurveyTextVo>> texts = new LinkedHashMap<>();
            for (Map.Entry<Integer, List<SurveyTextDto>> entry : dto.getTexts().entrySet()) {
                texts.put(entry.getKey(), SurveyConverter.toTextVoList(entry.getValue()));
            }
            vo.setTexts(texts);
        }
        return vo;
    }

    public static TextsVo toTextsVo(Integer lang, List<SurveyTextDto> texts) {
        TextsVo vo = new TextsVo();
        vo.setLang(lang);
        vo.setTexts(SurveyConverter.toTextVoList(texts));
        return vo;
    }

    public static AnswerSubmitDto toSubmitDto(AnswerSubmitVo reqVo) {
        AnswerSubmitDto dto = new AnswerSubmitDto();
        if (reqVo == null) {
            return dto;
        }
        dto.setLinkNo(reqVo.getLinkNo());
        dto.setDurationSeconds(reqVo.getDurationSeconds());
        dto.setSubmitLang(reqVo.getSubmitLang());
        dto.setVisitDeptId(reqVo.getVisitDeptId());
        dto.setVisitDeptName(reqVo.getVisitDeptName());
        dto.setVisitType(reqVo.getVisitType());
        dto.setBizKey(reqVo.getBizKey());
        dto.setBizSerial(reqVo.getBizSerial());
        dto.setBatchNo(reqVo.getBatchNo());
        dto.setDeviceToken(reqVo.getDeviceToken());
        if (reqVo.getAnswers() != null) {
            List<AnswerItemDto> items = new ArrayList<>();
            for (AnswerItemVo itemVo : reqVo.getAnswers()) {
                if (itemVo == null) {
                    continue;
                }
                AnswerItemDto item = new AnswerItemDto();
                item.setQuestionId(itemVo.getQuestionId());
                item.setOptions(itemVo.getOptions());
                item.setText(itemVo.getText());
                item.setRatingValue(itemVo.getRatingValue());
                item.setJson(itemVo.getJson());
                items.add(item);
            }
            dto.setAnswers(items);
        }
        return dto;
    }

    public static AnswerSubmitResultVo toSubmitResultVo(AnswerSubmitResultDto dto) {
        AnswerSubmitResultVo vo = new AnswerSubmitResultVo();
        if (dto != null) {
            vo.setAnswerId(dto.getAnswerId());
            vo.setRevision(dto.getRevision());
            vo.setSubmitTime(dto.getSubmitTime());
        }
        return vo;
    }

    public static String toAnswersJson(DraftSaveVo vo) {
        return vo == null || vo.getAnswers() == null ? null : vo.getAnswers().toString();
    }

    public static DraftVo toDraftVo(AnswerDraftDto dto) {
        if (dto == null) {
            return null;
        }
        DraftVo vo = new DraftVo();
        vo.setAnswers(dto.getAnswers());
        vo.setUpdateTime(dto.getUpdateTime());
        vo.setExpireTime(dto.getExpireTime());
        return vo;
    }

    // ---------- 管理端 ----------

    public static AnswerQueryDto toQueryDto(AnswerPageReqVo reqVo) {
        AnswerQueryDto dto = new AnswerQueryDto();
        if (reqVo == null) {
            return dto;
        }
        dto.setSurveyId(reqVo.getSurveyId());
        dto.setValidFlag(reqVo.getValidFlag());
        dto.setPool(reqVo.getPool());
        dto.setAnonymityLevel(reqVo.getAnonymityLevel());
        dto.setChannelCode(reqVo.getChannelCode());
        dto.setVisitType(reqVo.getVisitType());
        dto.setVisitDeptId(reqVo.getVisitDeptId());
        return dto;
    }

    public static AnswerVo toAnswerVo(SurveyAnswerDto dto) {
        AnswerVo vo = new AnswerVo();
        if (dto == null) {
            return vo;
        }
        vo.setId(dto.getId());
        vo.setSurveyId(dto.getSurveyId());
        vo.setVersionId(dto.getVersionId());
        vo.setVersionNo(dto.getVersionNo());
        int level = dto.getAnonymityLevel() == null ? 3 : dto.getAnonymityLevel();
        boolean fullyAnonymous = level == 1;
        vo.setUserName(fullyAnonymous ? "匿名" : maskName(dto.getUserName()));
        vo.setDeptName(fullyAnonymous ? "匿名" : dto.getDeptName());
        vo.setAnonymityLevel(dto.getAnonymityLevel());
        vo.setPool(dto.getPool());
        vo.setPoolLabel(dto.getPool() == null ? null : (dto.getPool() == 1 ? "匿名池" : "实名池"));
        vo.setStatus(dto.getStatus());
        vo.setValidFlag(dto.getValidFlag());
        vo.setInvalidReason(dto.getInvalidReason());
        vo.setRevision(dto.getRevision());
        vo.setRatingCount(dto.getRatingCount());
        vo.setUserScore(dto.getUserScore());
        vo.setFullScore(dto.getFullScore());
        vo.setScoreRate(dto.getScoreRate());
        vo.setSatisfactionScore(dto.getSatisfactionScore());
        vo.setVisitDeptId(dto.getVisitDeptId());
        vo.setVisitDeptName(dto.getVisitDeptName());
        vo.setVisitType(dto.getVisitType());
        vo.setChannelCode(dto.getChannelCode());
        vo.setSubmitTime(dto.getSubmitTime());
        vo.setDurationSeconds(dto.getDurationSeconds());
        vo.setProcessFlag(dto.getProcessFlag());
        return vo;
    }

    public static List<AnswerVo> toAnswerVoList(List<SurveyAnswerDto> list) {
        List<AnswerVo> result = new ArrayList<>();
        if (list != null) {
            list.forEach(dto -> result.add(toAnswerVo(dto)));
        }
        return result;
    }

    public static AnswerDetailVo toDetailVo(AnswerDetailDto dto) {
        AnswerDetailVo vo = new AnswerDetailVo();
        if (dto == null) {
            return vo;
        }
        vo.setAnswer(toAnswerVo(dto.getAnswer()));
        List<AnswerRenderItemVo> items = new ArrayList<>();
        if (dto.getItems() != null) {
            for (AnswerRenderItemDto itemDto : dto.getItems()) {
                AnswerRenderItemVo item = new AnswerRenderItemVo();
                item.setQuestionId(itemDto.getQuestionId());
                item.setQuestionNo(itemDto.getQuestionNo());
                item.setQuestionType(itemDto.getQuestionType());
                item.setQuestionTitle(itemDto.getQuestionTitle());
                item.setRequired(itemDto.getRequired());
                item.setAnswered(itemDto.getAnswered());
                item.setRender(itemDto.getRender());
                items.add(item);
            }
        }
        vo.setItems(items);
        return vo;
    }

    public static AnswerMetricsVo toMetricsVo(AnswerMetricsDto dto) {
        AnswerMetricsVo vo = new AnswerMetricsVo();
        if (dto == null) {
            return vo;
        }
        vo.setSurveyId(dto.getSurveyId());
        vo.setTarget(dto.getTarget());
        vo.setTotalCount(dto.getTotalCount());
        vo.setValidCount(dto.getValidCount());
        vo.setPendingCount(dto.getPendingCount());
        vo.setCompletionRate(dto.getCompletionRate());
        vo.setValidRate(dto.getValidRate());
        vo.setAvgDurationSeconds(dto.getAvgDurationSeconds());
        return vo;
    }

    public static PoolStatsVo toPoolStatsVo(PoolStatsDto dto) {
        PoolStatsVo vo = new PoolStatsVo();
        if (dto == null) {
            return vo;
        }
        vo.setSurveyId(dto.getSurveyId());
        vo.setAnonymousCount(dto.getAnonymousCount());
        vo.setRealNameCount(dto.getRealNameCount());
        vo.setTotalCount(dto.getTotalCount());
        return vo;
    }

    public static List<AnswerExportVo> toExportVoList(List<AnswerExportDto> list) {
        List<AnswerExportVo> result = new ArrayList<>();
        if (list == null) {
            return result;
        }
        for (AnswerExportDto dto : list) {
            AnswerExportVo vo = new AnswerExportVo();
            vo.setAnswerId(dto.getAnswerId());
            vo.setAnonymityLabel(dto.getAnonymityLabel());
            vo.setUserName(dto.getUserName());
            vo.setVisitDeptName(dto.getVisitDeptName());
            vo.setVisitTypeLabel(dto.getVisitTypeLabel());
            vo.setSatisfactionScore(dto.getSatisfactionScore());
            vo.setSubmitTime(dto.getSubmitTime());
            vo.setValidLabel(dto.getValidLabel());
            vo.setInvalidReason(dto.getInvalidReason());
            vo.setPoolLabel(dto.getPoolLabel());
            vo.setChannelCode(dto.getChannelCode());
            vo.setBizKeyMasked(dto.getBizKeyMasked());
            vo.setRevision(dto.getRevision());
            result.add(vo);
        }
        return result;
    }

    private static String maskName(String name) {
        if (StringUtils.isBlank(name) || name.length() <= 1) {
            return name;
        }
        return name.charAt(0) + "*".repeat(name.length() - 1);
    }
}
