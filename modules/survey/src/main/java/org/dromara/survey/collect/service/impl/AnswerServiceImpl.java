package org.dromara.survey.collect.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.model.LoginUser;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.survey.collect.domain.SurveyAnswer;
import org.dromara.survey.collect.domain.SurveyAnswerDetail;
import org.dromara.survey.collect.domain.SurveyAnswerDraft;
import org.dromara.survey.collect.domain.SurveyLink;
import org.dromara.survey.collect.event.AnswerSubmittedEvent;
import org.dromara.survey.collect.mapper.SurveyAnswerDetailMapper;
import org.dromara.survey.collect.mapper.SurveyAnswerDraftMapper;
import org.dromara.survey.collect.mapper.SurveyAnswerMapper;
import org.dromara.survey.collect.mapper.SurveyLinkMapper;
import org.dromara.survey.collect.service.IAnswerService;
import org.dromara.survey.collect.service.ISurveyDeliveryService;
import org.dromara.survey.collect.domain.dto.AnswerDetailDto;
import org.dromara.survey.collect.domain.dto.AnswerDraftDto;
import org.dromara.survey.collect.domain.dto.AnswerExportDto;
import org.dromara.survey.collect.domain.dto.AnswerRenderItemDto;
import org.dromara.survey.collect.domain.dto.AnswerItemDto;
import org.dromara.survey.collect.domain.dto.AnswerMetricsDto;
import org.dromara.survey.collect.domain.dto.AnswerQueryDto;
import org.dromara.survey.collect.domain.dto.AnswerSubmitDto;
import org.dromara.survey.collect.domain.dto.AnswerSubmitResultDto;
import org.dromara.survey.collect.domain.dto.PoolStatsDto;
import org.dromara.survey.collect.domain.dto.AppSurveyDetailDto;
import org.dromara.survey.collect.domain.dto.SurveyAnswerDto;
import org.dromara.survey.collect.domain.dto.SurveyEntryDto;
import org.dromara.survey.engine.i18n.TextLocalizer;
import org.dromara.survey.engine.logic.LogicPathEngine;
import org.dromara.survey.engine.logic.LogicPathResult;
import org.dromara.survey.engine.logic.LogicQuestion;
import org.dromara.survey.engine.logic.LogicRule;
import org.dromara.survey.engine.param.ParamContext;
import org.dromara.survey.engine.question.AnswerValue;
import org.dromara.survey.engine.question.EngineJson;
import org.dromara.survey.engine.question.OptionItem;
import org.dromara.survey.engine.question.QuestionPayload;
import org.dromara.survey.engine.question.QuestionSupport;
import org.dromara.survey.engine.question.RenderContext;
import org.dromara.survey.engine.spi.FileReferenceValidator;
import org.dromara.survey.engine.spi.FileUrlSigner;
import org.dromara.survey.support.service.IFileService;
import org.springframework.beans.factory.ObjectProvider;
import org.dromara.survey.engine.question.QuestionValidator;
import org.dromara.survey.support.utils.JsonSupport;
import org.dromara.survey.survey.domain.Question;
import org.dromara.survey.survey.domain.SurveyInfo;
import org.dromara.survey.survey.domain.SurveyLogicRule;
import org.dromara.survey.survey.domain.SurveyVersion;
import org.dromara.survey.survey.domain.SurveyVersionQuestion;
import org.dromara.survey.survey.domain.enums.QuestionEnableEnum;
import org.dromara.survey.survey.domain.enums.SurveyStatusEnum;
import org.dromara.survey.survey.domain.enums.VersionStatusEnum;
import org.dromara.survey.survey.mapper.QuestionMapper;
import org.dromara.survey.survey.mapper.SurveyInfoMapper;
import org.dromara.survey.survey.mapper.SurveyLogicRuleMapper;
import org.dromara.survey.survey.mapper.SurveyVersionMapper;
import org.dromara.survey.survey.mapper.SurveyVersionQuestionMapper;
import org.dromara.survey.survey.service.ISurveyTextService;
import org.dromara.survey.survey.domain.dto.LogicRuleDto;
import org.dromara.survey.survey.domain.dto.SurveyTextDto;
import org.dromara.survey.survey.domain.dto.VersionQuestionDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 作答与回收服务实现
 * <p>提交链路：频控 → 生效版本/窗口校验 → 逻辑路径重算 → 规则求值 → 逐题 handler 校验 → 评分快照 → 唯一性决策 → 事务写库。</p>
 */
@Service
@RequiredArgsConstructor
public class AnswerServiceImpl implements IAnswerService {

    private static final String ANON_SALT = "survey-anon-salt";
    private static final int DRAFT_MAX_KB = 256;
    private static final int DRAFT_EXPIRE_HOURS = 72;
    private static final int TRANSLATE_CONFIRMED = 2;
    private static final Map<Integer, String> ANONYMITY_LABELS = Map.of(1, "完全匿名", 2, "半匿名", 3, "可追溯实名");
    private static final Map<Integer, String> POOL_LABELS = Map.of(1, "匿名池", 2, "实名池");
    private static final Map<Integer, String> VISIT_TYPE_LABELS = Map.of(1, "门诊", 2, "急诊", 3, "住院", 4, "体检", 5, "其他");

    private final SurveyVersionMapper versionMapper;
    private final SurveyInfoMapper surveyInfoMapper;
    private final SurveyVersionQuestionMapper relationMapper;
    private final QuestionMapper questionMapper;
    private final SurveyLogicRuleMapper logicRuleMapper;
    private final SurveyAnswerMapper answerMapper;
    private final SurveyAnswerDetailMapper detailMapper;
    private final SurveyAnswerDraftMapper draftMapper;
    private final SurveyLinkMapper linkMapper;
    private final QuestionValidator questionValidator;
    private final AnswerRateLimiter rateLimiter;
    private final ISurveyTextService textService;
    private final ObjectProvider<FileUrlSigner> fileUrlSignerProvider;
    private final ObjectProvider<FileReferenceValidator> fileReferenceValidatorProvider;
    private final IFileService fileService;
    private final ISurveyDeliveryService deliveryService;
    private final ApplicationEventPublisher eventPublisher;

    @Value("${survey.i18n.texts-inline-max-bytes:262144}")
    private long textsInlineMaxBytes = 262144L;

    // ---------- C 端接口 ----------

    /** 入口解析（链接校验 + 状态） */
    @Override
    public SurveyEntryDto entry(String linkNo) {
        SurveyLink link = linkMapper.selectOne(Wrappers.<SurveyLink>lambdaQuery()
            .eq(SurveyLink::getLinkNo, linkNo)
            .last("limit 1"));
        if (link == null || !Integer.valueOf(0).equals(link.getStatus())) {
            throw new ServiceException("链接不存在或已失效");
        }
        Date now = new Date();
        if (link.getExpireTime() != null && now.after(link.getExpireTime())) {
            throw new ServiceException("链接已过期");
        }
        SurveyInfo survey = surveyInfoMapper.selectById(link.getSurveyId());
        if (survey == null || SurveyStatusEnum.DELETED.getCode().equals(survey.getStatus())) {
            throw new ServiceException("问卷不存在");
        }
        SurveyEntryDto dto = new SurveyEntryDto();
        dto.setSurveyId(link.getSurveyId());
        dto.setTitle(survey.getTitle());
        dto.setCoverImage(survey.getCoverImage());
        SurveyVersion version = survey.getActiveVersionId() == null ? null : versionMapper.selectById(survey.getActiveVersionId());
        if (version == null || !VersionStatusEnum.ACTIVE.getCode().equals(version.getStatus())) {
            dto.setEntryStatus(3);
            dto.setEntryStatusLabel("已失效");
            return dto;
        }
        dto.setVersionId(version.getId());
        dto.setDescription(version.getDescription());
        dto.setAnonymityLevel(version.getAnonymityLevel());
        if (version.getStartTime() != null && now.before(version.getStartTime())) {
            dto.setEntryStatus(1);
            dto.setEntryStatusLabel("未开始");
        } else if (version.getEndTime() != null && now.after(version.getEndTime())) {
            dto.setEntryStatus(2);
            dto.setEntryStatusLabel("已结束");
        } else {
            dto.setEntryStatus(0);
            dto.setEntryStatusLabel("进行中");
        }
        if (version.getEndTime() != null) {
            long remainMs = version.getEndTime().getTime() - now.getTime();
            dto.setRemainingDays(remainMs <= 0 ? 0 : (remainMs + 86_399_999L) / 86_400_000L);
        }
        return dto;
    }

    /** 作答页问卷详情 */
    @Override
    public AppSurveyDetailDto detail(Long surveyId, Integer lang) {
        SurveyInfo survey = requirePublishedSurvey(surveyId);
        SurveyVersion version = requireActiveVersion(survey);
        AppSurveyDetailDto dto = new AppSurveyDetailDto();
        dto.setSurveyId(surveyId);
        dto.setVersionId(version.getId());
        dto.setVersionNo(version.getVersionNo());
        dto.setTitle(version.getTitle() != null ? version.getTitle() : survey.getTitle());
        dto.setDescription(version.getDescription());
        dto.setCoverImage(version.getCoverImage() != null ? version.getCoverImage() : survey.getCoverImage());
        dto.setAnonymous(version.getAnonymous());
        dto.setAnonymityLevel(version.getAnonymityLevel());
        dto.setLimitScope(version.getLimitScope());
        dto.setAnswerMode(version.getAnswerMode());
        dto.setAllowDraft(version.getAllowDraft());
        dto.setAllowViewAfterSubmit(version.getAllowViewAfterSubmit());
        dto.setAfterSubmitMode(version.getAfterSubmitMode());
        dto.setThanksText(version.getThanksText());
        dto.setRedirectUrl(version.getRedirectUrl());
        dto.setRedirectText(version.getRedirectText());
        dto.setRedirectDelaySeconds(version.getRedirectDelaySeconds());
        dto.setMinDurationSeconds(version.getMinDurationSeconds());
        dto.setDefaultLang(version.getDefaultLang() == null ? 0 : version.getDefaultLang());
        dto.setSupportedLangs(version.getSupportLangs() == null || version.getSupportLangs().isEmpty()
            ? List.of(dto.getDefaultLang()) : version.getSupportLangs());
        int currentLang = lang != null && dto.getSupportedLangs().contains(lang) ? lang : dto.getDefaultLang();
        dto.setCurrentLang(currentLang);
        dto.setLayoutJson(version.getLayoutJson());
        dto.setQuestions(loadVersionQuestions(version));
        dto.setLogicRules(loadLogicRules(version.getId()));
        fillTexts(dto, version);
        return dto;
    }

    /** 按语言分组组装统一视图文本；体积超阈值降级为当前语言 + 默认语言 */
    private void fillTexts(AppSurveyDetailDto dto, SurveyVersion version) {
        Map<Integer, List<SurveyTextDto>> grouped = new LinkedHashMap<>();
        List<SurveyTextDto> all = textService.listTexts(version.getId());
        for (SurveyTextDto item : all) {
            if (!Integer.valueOf(TRANSLATE_CONFIRMED).equals(item.getTranslateStatus())
                || StringUtils.isBlank(item.getText())) {
                continue;
            }
            int itemLang = item.getLang() == null ? dto.getDefaultLang() : item.getLang();
            if (!dto.getSupportedLangs().contains(itemLang)) {
                continue;
            }
            grouped.computeIfAbsent(itemLang, k -> new ArrayList<>()).add(item);
        }
        try {
            long bytes = JsonUtils.toJsonString(grouped).getBytes(StandardCharsets.UTF_8).length;
            if (bytes > textsInlineMaxBytes) {
                Map<Integer, List<SurveyTextDto>> slim = new LinkedHashMap<>();
                List<SurveyTextDto> cur = grouped.get(dto.getCurrentLang());
                if (cur != null) {
                    slim.put(dto.getCurrentLang(), cur);
                }
                List<SurveyTextDto> def = grouped.get(dto.getDefaultLang());
                if (def != null) {
                    slim.putIfAbsent(dto.getDefaultLang(), def);
                }
                grouped = slim;
                dto.setTextsPartial(true);
            } else {
                dto.setTextsPartial(false);
            }
        } catch (Exception e) {
            dto.setTextsPartial(false);
        }
        dto.setTexts(grouped);
    }

    /** 指定语言增量文本 */
    @Override
    public List<SurveyTextDto> texts(Long surveyId, Integer lang) {
        SurveyInfo survey = requirePublishedSurvey(surveyId);
        SurveyVersion version = requireActiveVersion(survey);
        int defaultLang = version.getDefaultLang() == null ? 0 : version.getDefaultLang();
        int targetLang = lang != null ? lang : defaultLang;
        List<Integer> supported = version.getSupportLangs() == null || version.getSupportLangs().isEmpty()
            ? List.of(defaultLang) : version.getSupportLangs();
        if (!supported.contains(targetLang)) {
            throw new ServiceException("不支持的语言码: " + targetLang);
        }
        List<SurveyTextDto> result = new ArrayList<>();
        for (SurveyTextDto item : textService.listTexts(version.getId())) {
            if (targetLang == (item.getLang() == null ? -1 : item.getLang())
                && Integer.valueOf(TRANSLATE_CONFIRMED).equals(item.getTranslateStatus())
                && StringUtils.isNotBlank(item.getText())) {
                result.add(item);
            }
        }
        return result;
    }

    /** 提交答卷 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public AnswerSubmitResultDto submit(Long surveyId, AnswerSubmitDto dto, String clientIp) {
        SurveyInfo survey = requirePublishedSurvey(surveyId);
        SurveyVersion version = requireActiveVersion(survey);
        LoginUser loginUser = currentLoginUser();
        Long userId = loginUser == null ? null : loginUser.getUserId();
        boolean anonymous = isAnonymous(version) || userId == null;
        String anonKey = deriveAnonKey(surveyId, clientIp);
        String subject = anonymous ? "A:" + anonKey : "U:" + userId;
        rateLimiter.checkSubmit(clientIp == null ? "unknown" : clientIp, subject);

        if (dto.getVisitType() != null && (dto.getVisitType() < 1 || dto.getVisitType() > 5)) {
            throw new ServiceException("就诊类型不合法");
        }

        List<SurveyVersionQuestion> relations = relationMapper.selectList(
            Wrappers.<SurveyVersionQuestion>lambdaQuery()
                .eq(SurveyVersionQuestion::getVersionId, version.getId())
                .eq(SurveyVersionQuestion::getEnable, QuestionEnableEnum.ENABLED.getCode())
                .orderByAsc(SurveyVersionQuestion::getQuestionNo));
        Map<Long, SurveyVersionQuestion> relationMap = new HashMap<>();
        Map<Integer, SurveyVersionQuestion> relationByNo = new LinkedHashMap<>();
        Set<Long> questionIds = new HashSet<>();
        for (SurveyVersionQuestion relation : relations) {
            relationMap.put(relation.getId(), relation);
            relationByNo.put(relation.getQuestionNo(), relation);
            questionIds.add(relation.getQuestionId());
        }
        Map<Long, Question> questionMap = new HashMap<>();
        if (!questionIds.isEmpty()) {
            questionMapper.selectBatchIds(questionIds).forEach(q -> questionMap.put(q.getId(), q));
        }
        List<LogicRule> engineRules = new ArrayList<>();
        for (SurveyLogicRule rule : logicRuleMapper.selectList(Wrappers.<SurveyLogicRule>lambdaQuery()
            .eq(SurveyLogicRule::getVersionId, version.getId()))) {
            engineRules.add(new LogicRule(rule.getRuleType() == null ? 0 : rule.getRuleType(),
                rule.getSrcQuestionId(), rule.getSrcQuestionNo(), JsonSupport.toStringList(rule.getSrcOptionKeys()),
                rule.getTargetQuestionId(), rule.getTargetQuestionNo(),
                Integer.valueOf(1).equals(rule.getJumpEndFlag())));
        }
        List<LogicQuestion> logicQuestions = new ArrayList<>();
        for (SurveyVersionQuestion relation : relations) {
            Question q = questionMap.get(relation.getQuestionId());
            if (q == null) {
                continue;
            }
            logicQuestions.add(new LogicQuestion(relation.getId(), relation.getQuestionNo(),
                q.getQuestionType() == null ? 0 : q.getQuestionType(),
                Integer.valueOf(1).equals(relation.getRequired()), parseOptionKeys(q.getOptions()), relation.getRuleJson()));
        }

        // 解析提交答案
        Map<Integer, AnswerValue> answersByNo = new HashMap<>();
        Map<Integer, AnswerItemDto> itemsByNo = new HashMap<>();
        List<Long> unknownIds = new ArrayList<>();
        if (dto.getAnswers() != null) {
            for (AnswerItemDto item : dto.getAnswers()) {
                if (item == null) {
                    continue;
                }
                SurveyVersionQuestion relation = item.getQuestionId() == null ? null : relationMap.get(item.getQuestionId());
                if (relation == null) {
                    unknownIds.add(item.getQuestionId());
                    continue;
                }
                Integer no = relation.getQuestionNo();
                if (answersByNo.containsKey(no)) {
                    throw new ServiceException("题目重复提交: " + no);
                }
                answersByNo.put(no, toAnswerValue(item));
                itemsByNo.put(no, item);
            }
        }
        if (!unknownIds.isEmpty()) {
            if (answersByNo.isEmpty()) {
                throw new ServiceException("问卷已更新，请重新作答");
            }
            throw new ServiceException("题目不存在: " + unknownIds.get(0));
        }

        ParamContext paramCtx = new ParamContext("PUBLIC",
            loginUser == null ? null : loginUser.getDeptId(),
            loginUser == null ? null : loginUser.getDeptName(), null, null, Map.of());
        LogicPathResult path = LogicPathEngine.recalculate(logicQuestions, engineRules, answersByNo, paramCtx);
        Set<Integer> skippedOrHidden = new HashSet<>();
        skippedOrHidden.addAll(path.skippedNos());
        skippedOrHidden.addAll(path.hiddenNos());
        for (Integer no : skippedOrHidden) {
            if (hasAnswer(answersByNo.get(no))) {
                throw new ServiceException("作答路径不合法：包含未到达题目的答案");
            }
        }
        Set<Integer> visibleNos = new HashSet<>(path.effectiveVisibleNos());
        Set<Integer> requiredNos = new HashSet<>(path.effectiveRequiredNos());
        Set<Integer> reachedNos = new HashSet<>(path.reachedNos());

        // 逐题校验 + 评分快照
        List<SurveyAnswerDetail> details = new ArrayList<>();
        List<Long> pendingFileIds = new ArrayList<>();
        int ratingCount = 0;
        BigDecimal userScore = BigDecimal.ZERO;
        BigDecimal fullScore = BigDecimal.ZERO;
        for (SurveyVersionQuestion relation : relations) {
            Integer no = relation.getQuestionNo();
            if (!reachedNos.contains(no) || !visibleNos.contains(no)) {
                continue;
            }
            Question q = questionMap.get(relation.getQuestionId());
            if (q == null) {
                continue;
            }
            AnswerValue answer = answersByNo.get(no);
            boolean required = requiredNos.contains(no);
            int type = q.getQuestionType() == null ? 0 : q.getQuestionType();
            int ratingMode = q.getRatingMode() == null ? 0 : q.getRatingMode();
            QuestionPayload payload = new QuestionPayload(type, q.getOptions(), q.getOptionsSchema(),
                q.getMinValue(), q.getMaxValue(), q.getTextMaxLength(), required, ratingMode);
            if (type == 2 && ratingMode == 1 && answer != null && StringUtils.isNotBlank(answer.options())) {
                List<String> keys = EngineJson.optionKeys(answer.options());
                if (keys.size() == 1) {
                    BigDecimal score = optionScore(q.getOptions(), keys.get(0));
                    if (answer.rating() != null && answer.rating().compareTo(score) != 0) {
                        throw new ServiceException("评分分值无效");
                    }
                    answer = new AnswerValue(answer.options(), answer.text(), score, answer.json());
                }
            }
            List<String> pool = path.optionPoolByQuestion().get(no);
            if (pool != null && answer != null) {
                for (String key : EngineJson.optionKeys(answer.options())) {
                    if (!pool.contains(key)) {
                        throw new ServiceException("选项不存在: " + key);
                    }
                }
            }
            questionValidator.validateAnswer(payload, answer);
            if (!hasAnswer(answer)) {
                continue;
            }
            if (type == 10 && answer.json() != null) {
                FileReferenceValidator refValidator = fileReferenceValidatorProvider.getIfAvailable();
                JsonNode filesNode = EngineJson.parse(answer.json());
                if (filesNode != null && filesNode.isArray()) {
                    for (JsonNode f : filesNode) {
                        String fid = f.path("fileId").asText(null);
                        if (fid == null) {
                            continue;
                        }
                        Long fileKey;
                        try {
                            fileKey = Long.valueOf(fid);
                        } catch (NumberFormatException e) {
                            throw new ServiceException("文件ID非法: " + fid);
                        }
                        if (refValidator != null) {
                            refValidator.validate(fileKey);
                        }
                        pendingFileIds.add(fileKey);
                    }
                }
            }
            SurveyAnswerDetail detail = new SurveyAnswerDetail();
            detail.setQuestionId(relation.getId());
            detail.setAnswerOptions(answer.options());
            detail.setAnswerText(answer.text());
            detail.setRatingValue(answer.rating());
            detail.setAnswerJson(answer.json());
            detail.setScoreFlag(0);
            if (type == 2 && answer.rating() != null) {
                BigDecimal full = q.getMaxValue();
                if (full == null) {
                    full = payload.maxValue();
                }
                if (full != null) {
                    ratingCount++;
                    userScore = userScore.add(answer.rating());
                    fullScore = fullScore.add(full);
                    detail.setScoreFlag(1);
                    detail.setUserScore(answer.rating());
                    detail.setFullScore(full);
                }
            }
            details.add(detail);
        }

        validateBizKey(version, dto);
        BigDecimal scoreRate = null;
        if (ratingCount > 0 && fullScore.compareTo(BigDecimal.ZERO) > 0) {
            scoreRate = userScore.multiply(BigDecimal.valueOf(100)).divide(fullScore, 2, RoundingMode.HALF_UP);
        }
        String uniqueKey = buildUniqueKey(version, surveyId, dto, anonymous, userId, anonKey);
        int submitLang = resolveSubmitLang(version, dto.getSubmitLang());
        int anonymityLevel = version.getAnonymityLevel() == null ? (isAnonymous(version) ? 1 : 3) : version.getAnonymityLevel();
        int validFlag = 1;
        String invalidReason = null;
        if (dto.getDurationSeconds() != null && version.getMinDurationSeconds() != null
            && version.getMinDurationSeconds() > 0 && dto.getDurationSeconds() < version.getMinDurationSeconds()) {
            validFlag = 0;
            invalidReason = "TOO_FAST";
        }
        String logicPathJson = buildLogicPathJson(path);

        SurveyLink link = null;
        if (StringUtils.isNotBlank(dto.getLinkNo())) {
            link = linkMapper.selectOne(Wrappers.<SurveyLink>lambdaQuery()
                .eq(SurveyLink::getLinkNo, dto.getLinkNo()).last("limit 1"));
            if (link == null || !Integer.valueOf(0).equals(link.getStatus())) {
                throw new ServiceException("链接不存在或已失效");
            }
            if (link.getExpireTime() != null && new Date().after(link.getExpireTime())) {
                throw new ServiceException("链接已过期");
            }
            if (!surveyId.equals(link.getSurveyId())) {
                throw new ServiceException("链接与问卷不匹配");
            }
        }
        Date now = new Date();
        if (uniqueKey != null) {
            SurveyAnswer existing = answerMapper.selectOne(Wrappers.<SurveyAnswer>lambdaQuery()
                .eq(SurveyAnswer::getUniqueKey, uniqueKey).last("limit 1"));
            if (existing != null) {
                if (!Integer.valueOf(2).equals(version.getAnswerMode())) {
                    throw new ServiceException("您已提交过该问卷");
                }
                if (Integer.valueOf(2).equals(existing.getStatus())) {
                    throw new ServiceException("作废答卷不可修改");
                }
                int revision = (existing.getRevision() == null ? 1 : existing.getRevision()) + 1;
                existing.setRevision(revision);
                existing.setSubmitTime(now);
                existing.setDurationSeconds(dto.getDurationSeconds());
                existing.setRatingCount(ratingCount);
                existing.setUserScore(ratingCount > 0 ? userScore : null);
                existing.setFullScore(ratingCount > 0 ? fullScore : null);
                existing.setScoreRate(scoreRate);
                existing.setSatisfactionScore(scoreRate);
                existing.setLogicPathJson(logicPathJson);
                existing.setClientIp(clientIp);
                existing.setVisitDeptId(dto.getVisitDeptId());
                existing.setVisitDeptName(dto.getVisitDeptName());
                existing.setVisitType(dto.getVisitType());
                existing.setBizKey(dto.getBizKey());
                existing.setBizSerial(dto.getBizSerial());
                existing.setBatchNo(dto.getBatchNo());
                existing.setSubmitLang(submitLang);
                existing.setValidFlag(validFlag);
                existing.setInvalidReason(invalidReason);
                answerMapper.update(null, Wrappers.<SurveyAnswer>lambdaUpdate()
                    .eq(SurveyAnswer::getId, existing.getId())
                    .set(SurveyAnswer::getRevision, existing.getRevision())
                    .set(SurveyAnswer::getSubmitTime, existing.getSubmitTime())
                    .set(SurveyAnswer::getDurationSeconds, existing.getDurationSeconds())
                    .set(SurveyAnswer::getRatingCount, existing.getRatingCount())
                    .set(SurveyAnswer::getUserScore, existing.getUserScore())
                    .set(SurveyAnswer::getFullScore, existing.getFullScore())
                    .set(SurveyAnswer::getScoreRate, existing.getScoreRate())
                    .set(SurveyAnswer::getSatisfactionScore, existing.getSatisfactionScore())
                    .set(SurveyAnswer::getLogicPathJson, existing.getLogicPathJson())
                    .set(SurveyAnswer::getClientIp, existing.getClientIp())
                    .set(SurveyAnswer::getVisitDeptId, existing.getVisitDeptId())
                    .set(SurveyAnswer::getVisitDeptName, existing.getVisitDeptName())
                    .set(SurveyAnswer::getVisitType, existing.getVisitType())
                    .set(SurveyAnswer::getBizKey, existing.getBizKey())
                    .set(SurveyAnswer::getBizSerial, existing.getBizSerial())
                    .set(SurveyAnswer::getBatchNo, existing.getBatchNo())
                    .set(SurveyAnswer::getSubmitLang, existing.getSubmitLang())
                    .set(SurveyAnswer::getValidFlag, existing.getValidFlag())
                    .set(SurveyAnswer::getInvalidReason, existing.getInvalidReason()));
                detailMapper.delete(Wrappers.<SurveyAnswerDetail>lambdaQuery()
                    .eq(SurveyAnswerDetail::getAnswerId, existing.getId()));
                for (SurveyAnswerDetail detail : details) {
                    detail.setId(null);
                    detail.setAnswerId(existing.getId());
                    detailMapper.insert(detail);
                }
                if (!pendingFileIds.isEmpty()) {
                    fileService.bindFiles(existing.getId(), pendingFileIds);
                }
                deleteDraftInternal(surveyId, version.getId(), userId, anonKey, anonymous);
                // 修改答案（answer_mode=2）不重复计入投放回收量，但同样触发提交后事件
                eventPublisher.publishEvent(new AnswerSubmittedEvent(surveyId, version.getId(), existing.getId(),
                    now, existing.getChannelCode(), existing.getDeliveryId(), validFlag, false));
                return new AnswerSubmitResultDto(existing.getId(), revision, now);
            }
        }
        SurveyAnswer entity = new SurveyAnswer();
        entity.setSurveyId(surveyId);
        entity.setVersionId(version.getId());
        entity.setVersionNo(version.getVersionNo());
        if (!anonymous) {
            entity.setUserId(userId);
            entity.setUserName(displayName(loginUser));
            entity.setDeptId(loginUser == null ? null : loginUser.getDeptId());
            entity.setDeptName(loginUser == null ? null : loginUser.getDeptName());
        }
        entity.setVisitDeptId(dto.getVisitDeptId());
        entity.setVisitDeptName(dto.getVisitDeptName());
        entity.setVisitType(dto.getVisitType());
        entity.setAnonKey(anonymous ? anonKey : null);
        entity.setBizKey(dto.getBizKey());
        entity.setBizSerial(dto.getBizSerial());
        entity.setBatchNo(dto.getBatchNo());
        entity.setUniqueKey(uniqueKey);
        entity.setRevision(1);
        entity.setStatus(1);
        entity.setSubmitTime(now);
        entity.setDurationSeconds(dto.getDurationSeconds());
        entity.setRatingCount(ratingCount);
        entity.setUserScore(ratingCount > 0 ? userScore : null);
        entity.setFullScore(ratingCount > 0 ? fullScore : null);
        entity.setScoreRate(scoreRate);
        entity.setSatisfactionScore(scoreRate);
        entity.setLogicPathJson(logicPathJson);
        entity.setClientIp(clientIp);
        entity.setCreateTime(now);
        entity.setEnable(0);
        if (link != null) {
            entity.setDeliveryId(link.getDeliveryId());
            entity.setChannelCode(link.getChannelCode() == null ? "H5_LINK" : link.getChannelCode());
        }
        entity.setAnonymityLevel(anonymityLevel);
        entity.setPool(anonymityLevel == 1 ? 1 : 2);
        entity.setValidFlag(validFlag);
        entity.setInvalidReason(invalidReason);
        entity.setDeviceHash(hash(anonKey));
        entity.setProcessFlag(0);
        entity.setSubmitLang(submitLang);
        answerMapper.insert(entity);
        for (SurveyAnswerDetail detail : details) {
            detail.setAnswerId(entity.getId());
            detailMapper.insert(detail);
        }
        if (!pendingFileIds.isEmpty()) {
            fileService.bindFiles(entity.getId(), pendingFileIds);
        }
        boolean sampleReached = false;
        if (entity.getDeliveryId() != null) {
            sampleReached = deliveryService.recordAnswer(entity.getDeliveryId(), validFlag == 1);
        }
        deleteDraftInternal(surveyId, version.getId(), userId, anonKey, anonymous);
        // 事务提交后由监听器写 Outbox，投递 survey.submit / sample.reached Webhook（§3.7.5）
        eventPublisher.publishEvent(new AnswerSubmittedEvent(surveyId, version.getId(), entity.getId(), now,
            entity.getChannelCode(), entity.getDeliveryId(), validFlag, sampleReached));
        return new AnswerSubmitResultDto(entity.getId(), 1, now);
    }

    /** 保存草稿 */
    @Override
    public void saveDraft(Long surveyId, String answersJson, String clientIp) {
        SurveyInfo survey = requirePublishedSurvey(surveyId);
        SurveyVersion version = requireActiveVersion(survey);
        if (!Integer.valueOf(1).equals(version.getAllowDraft())) {
            throw new ServiceException("该问卷不支持保存草稿");
        }
        if (StringUtils.isBlank(answersJson)) {
            throw new ServiceException("草稿内容不能为空");
        }
        if (answersJson.getBytes(StandardCharsets.UTF_8).length > DRAFT_MAX_KB * 1024) {
            throw new ServiceException("草稿内容过大");
        }
        LoginUser user = currentLoginUser();
        Long userId = user == null ? null : user.getUserId();
        boolean anonymous = isAnonymous(version) || userId == null;
        String anonKey = deriveAnonKey(surveyId, clientIp);
        rateLimiter.checkDraft(anonymous ? "A:" + anonKey : "U:" + userId);
        String draftKey = draftKey(surveyId, version.getId(), userId, anonKey, anonymous);
        Date now = new Date();
        Date expire = new Date(now.getTime() + DRAFT_EXPIRE_HOURS * 3_600_000L);
        SurveyAnswerDraft existing = draftMapper.selectOne(Wrappers.<SurveyAnswerDraft>lambdaQuery()
            .eq(SurveyAnswerDraft::getDraftKey, draftKey).last("limit 1"));
        if (existing == null) {
            SurveyAnswerDraft draft = new SurveyAnswerDraft();
            draft.setSurveyId(surveyId);
            draft.setVersionId(version.getId());
            draft.setDraftKey(draftKey);
            draft.setUserId(anonymous ? null : userId);
            draft.setAnonKey(anonymous ? anonKey : null);
            draft.setAnswersJson(answersJson);
            draft.setClientIp(clientIp);
            draft.setSaveCount(1);
            draft.setExpireTime(expire);
            draft.setCreateTime(now);
            draft.setUpdateTime(now);
            draftMapper.insert(draft);
        } else {
            existing.setAnswersJson(answersJson);
            existing.setExpireTime(expire);
            existing.setSaveCount((existing.getSaveCount() == null ? 0 : existing.getSaveCount()) + 1);
            existing.setClientIp(clientIp);
            existing.setUpdateTime(now);
            draftMapper.updateById(existing);
        }
    }

    /** 读取草稿（无则返回 null） */
    @Override
    public AnswerDraftDto getDraft(Long surveyId, String clientIp) {
        SurveyInfo survey = requirePublishedSurvey(surveyId);
        SurveyVersion version = requireActiveVersion(survey);
        if (!Integer.valueOf(1).equals(version.getAllowDraft())) {
            throw new ServiceException("该问卷不支持保存草稿");
        }
        LoginUser user = currentLoginUser();
        Long userId = user == null ? null : user.getUserId();
        boolean anonymous = isAnonymous(version) || userId == null;
        String anonKey = deriveAnonKey(surveyId, clientIp);
        SurveyAnswerDraft draft = draftMapper.selectOne(Wrappers.<SurveyAnswerDraft>lambdaQuery()
            .eq(SurveyAnswerDraft::getDraftKey, draftKey(surveyId, version.getId(), userId, anonKey, anonymous))
            .last("limit 1"));
        if (draft == null) {
            return null;
        }
        Date now = new Date();
        if (draft.getExpireTime() != null && now.after(draft.getExpireTime())) {
            draftMapper.deleteById(draft.getId());
            return null;
        }
        AnswerDraftDto dto = new AnswerDraftDto();
        dto.setAnswers(JsonSupport.parse(draft.getAnswersJson()));
        dto.setUpdateTime(draft.getUpdateTime());
        dto.setExpireTime(draft.getExpireTime());
        return dto;
    }

    /** 删除草稿 */
    @Override
    public void deleteDraft(Long surveyId, String clientIp) {
        SurveyInfo survey = requirePublishedSurvey(surveyId);
        SurveyVersion version = requireActiveVersion(survey);
        LoginUser user = currentLoginUser();
        Long userId = user == null ? null : user.getUserId();
        boolean anonymous = isAnonymous(version) || userId == null;
        String anonKey = deriveAnonKey(surveyId, clientIp);
        draftMapper.delete(Wrappers.<SurveyAnswerDraft>lambdaQuery()
            .eq(SurveyAnswerDraft::getDraftKey, draftKey(surveyId, version.getId(), userId, anonKey, anonymous)));
    }

    // ---------- 管理端 ----------

    /** 管理端答卷分页 */
    @Override
    public Page<SurveyAnswerDto> page(AnswerQueryDto query, PageQuery pageQuery) {
        LambdaQueryWrapper<SurveyAnswer> lqw = buildQueryWrapper(query);
        lqw.orderByDesc(SurveyAnswer::getSubmitTime);
        Page<SurveyAnswer> page = answerMapper.selectPage(pageQuery.build(), lqw);
        Page<SurveyAnswerDto> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        List<SurveyAnswerDto> records = new ArrayList<>();
        for (SurveyAnswer entity : page.getRecords()) {
            records.add(toDto(entity));
        }
        result.setRecords(records);
        return result;
    }

    /**
     * 构建答卷查询条件
     */
    private LambdaQueryWrapper<SurveyAnswer> buildQueryWrapper(AnswerQueryDto query) {
        LambdaQueryWrapper<SurveyAnswer> lqw = Wrappers.lambdaQuery();
        lqw.eq(SurveyAnswer::getEnable, 0);
        if (query != null) {
            lqw.eq(query.getSurveyId() != null, SurveyAnswer::getSurveyId, query.getSurveyId());
            lqw.eq(query.getValidFlag() != null, SurveyAnswer::getValidFlag, query.getValidFlag());
            lqw.eq(query.getPool() != null, SurveyAnswer::getPool, query.getPool());
            lqw.eq(query.getAnonymityLevel() != null, SurveyAnswer::getAnonymityLevel, query.getAnonymityLevel());
            lqw.eq(StringUtils.isNotBlank(query.getChannelCode()), SurveyAnswer::getChannelCode, query.getChannelCode());
            lqw.eq(query.getVisitType() != null, SurveyAnswer::getVisitType, query.getVisitType());
            lqw.eq(query.getVisitDeptId() != null, SurveyAnswer::getVisitDeptId, query.getVisitDeptId());
        }
        return lqw;
    }

    /** 回收指标 */
    @Override
    public AnswerMetricsDto metrics(Long surveyId) {
        SurveyInfo survey = surveyInfoMapper.selectById(surveyId);
        if (survey == null) {
            throw new ServiceException("问卷不存在");
        }
        List<SurveyAnswer> answers = answerMapper.selectList(Wrappers.<SurveyAnswer>lambdaQuery()
            .eq(SurveyAnswer::getSurveyId, surveyId)
            .eq(SurveyAnswer::getEnable, 0)
            .ne(SurveyAnswer::getStatus, 2));
        long total = answers.size();
        long valid = answers.stream().filter(a -> Integer.valueOf(1).equals(a.getValidFlag())).count();
        long pending = answers.stream().filter(a -> !Integer.valueOf(1).equals(a.getProcessFlag())).count();
        long durationSum = 0;
        long durationCount = 0;
        for (SurveyAnswer answer : answers) {
            if (answer.getDurationSeconds() != null) {
                durationSum += answer.getDurationSeconds();
                durationCount++;
            }
        }
        AnswerMetricsDto dto = new AnswerMetricsDto();
        dto.setSurveyId(surveyId);
        dto.setTarget(null);
        dto.setTotalCount(total);
        dto.setValidCount(valid);
        dto.setPendingCount(pending);
        BigDecimal denom = BigDecimal.valueOf(total);
        dto.setValidRate(total == 0 ? null : BigDecimal.valueOf(valid).multiply(BigDecimal.valueOf(100))
            .divide(denom, 2, RoundingMode.HALF_UP));
        dto.setAvgDurationSeconds(durationCount == 0 ? null
            : BigDecimal.valueOf(durationSum).divide(BigDecimal.valueOf(durationCount), 2, RoundingMode.HALF_UP));
        return dto;
    }

    /** 标记已处理 */
    @Override
    public void markProcessed(Long answerId) {
        SurveyAnswer answer = answerMapper.selectById(answerId);
        if (answer == null) {
            throw new ServiceException("答卷不存在");
        }
        answer.setProcessFlag(1);
        answer.setProcessorId(LoginHelper.getUserId());
        answer.setProcessTime(new Date());
        answerMapper.updateById(answer);
    }


    /** 管理端答卷详情（按 handler.render 回显，业务键脱敏） */
    @Override
    public AnswerDetailDto answerDetail(Long answerId, boolean rawBizKey) {
        SurveyAnswer answer = answerMapper.selectById(answerId);
        if (answer == null || Integer.valueOf(1).equals(answer.getEnable())) {
            throw new ServiceException("答卷不存在");
        }
        SurveyVersion version = versionMapper.selectById(answer.getVersionId());
        if (version == null) {
            throw new ServiceException("问卷版本不存在");
        }
        SurveyAnswerDto answerDto = toDto(answer);
        if (!rawBizKey) {
            answerDto.setBizKey(maskBizKey(answer.getBizKey()));
        }
        AnswerDetailDto result = new AnswerDetailDto();
        result.setAnswer(answerDto);
        result.setItems(buildRenderItems(answer, version));
        return result;
    }

    /** 原始业务ID（院级管理员，写审计） */
    @Override
    public String rawBizKey(Long answerId) {
        SurveyAnswer answer = answerMapper.selectById(answerId);
        if (answer == null) {
            throw new ServiceException("答卷不存在");
        }
        return answer.getBizKey();
    }

    /** 导出数据（脱敏、不含 IP） */
    @Override
    public List<AnswerExportDto> exportList(AnswerQueryDto query) {
        List<SurveyAnswer> answers = queryAnswerList(query);
        List<AnswerExportDto> result = new ArrayList<>();
        for (SurveyAnswer a : answers) {
            AnswerExportDto row = new AnswerExportDto();
            row.setAnswerId(a.getId());
            int level = a.getAnonymityLevel() == null ? 3 : a.getAnonymityLevel();
            row.setAnonymityLabel(ANONYMITY_LABELS.getOrDefault(level, "未知"));
            row.setUserName(level == 1 ? "匿名" : (a.getUserName() == null ? "—" : maskName(a.getUserName())));
            row.setVisitDeptName(a.getVisitDeptName());
            row.setVisitTypeLabel(a.getVisitType() == null ? null : VISIT_TYPE_LABELS.getOrDefault(a.getVisitType(), String.valueOf(a.getVisitType())));
            row.setSatisfactionScore(a.getSatisfactionScore());
            row.setSubmitTime(a.getSubmitTime());
            row.setValidLabel(Integer.valueOf(1).equals(a.getValidFlag()) ? "有效" : "无效");
            row.setInvalidReason(a.getInvalidReason());
            row.setPoolLabel(a.getPool() == null ? null : POOL_LABELS.getOrDefault(a.getPool(), String.valueOf(a.getPool())));
            row.setChannelCode(a.getChannelCode());
            row.setBizKeyMasked(maskBizKey(a.getBizKey()));
            row.setRevision(a.getRevision());
            result.add(row);
        }
        return result;
    }

    /** 回收池统计 */
    @Override
    public PoolStatsDto poolStats(Long surveyId) {
        List<SurveyAnswer> answers = answerMapper.selectList(Wrappers.<SurveyAnswer>lambdaQuery()
            .eq(SurveyAnswer::getSurveyId, surveyId)
            .eq(SurveyAnswer::getEnable, 0)
            .ne(SurveyAnswer::getStatus, 2));
        long anonymous = answers.stream().filter(a -> Integer.valueOf(1).equals(a.getPool())).count();
        long realName = answers.stream().filter(a -> Integer.valueOf(2).equals(a.getPool())).count();
        PoolStatsDto dto = new PoolStatsDto();
        dto.setSurveyId(surveyId);
        dto.setAnonymousCount(anonymous);
        dto.setRealNameCount(realName);
        dto.setTotalCount((long) answers.size());
        return dto;
    }

    /** 我的答卷列表（当前主体） */
    @Override
    public List<SurveyAnswerDto> myAnswers(String clientIp) {
        LoginUser user = currentLoginUser();
        Long userId = user == null ? null : user.getUserId();
        List<SurveyAnswer> candidates = answerMapper.selectList(Wrappers.<SurveyAnswer>lambdaQuery()
            .eq(SurveyAnswer::getEnable, 0)
            .eq(SurveyAnswer::getStatus, 1)
            .orderByDesc(SurveyAnswer::getSubmitTime));
        List<SurveyAnswerDto> result = new ArrayList<>();
        for (SurveyAnswer a : candidates) {
            boolean mine;
            if (userId != null) {
                mine = userId.equals(a.getUserId());
            } else {
                mine = a.getUserId() == null && a.getAnonKey() != null
                    && a.getAnonKey().equals(deriveAnonKey(a.getSurveyId(), clientIp));
            }
            if (mine) {
                SurveyAnswerDto dto = toDto(a);
                dto.setBizKey(maskBizKey(a.getBizKey()));
                result.add(dto);
            }
        }
        return result;
    }

    /** 我的答卷详情（受 allow_view_after_submit 控制） */
    @Override
    public AnswerDetailDto myAnswerDetail(Long answerId, String clientIp) {
        SurveyAnswer answer = answerMapper.selectById(answerId);
        if (answer == null || Integer.valueOf(1).equals(answer.getEnable()) || !Integer.valueOf(1).equals(answer.getStatus())) {
            throw new ServiceException("答卷不存在");
        }
        LoginUser user = currentLoginUser();
        Long userId = user == null ? null : user.getUserId();
        boolean owned = (userId != null && userId.equals(answer.getUserId()))
            || (answer.getAnonKey() != null && answer.getAnonKey().equals(deriveAnonKey(answer.getSurveyId(), clientIp)));
        if (!owned) {
            throw new ServiceException("无权查看该答卷");
        }
        SurveyVersion version = versionMapper.selectById(answer.getVersionId());
        if (version != null && !Integer.valueOf(1).equals(version.getAllowViewAfterSubmit())) {
            throw new ServiceException("该问卷不支持提交后查看答卷");
        }
        return answerDetail(answerId, false);
    }

    /** 逐题按 handler.render 回显（隐藏/跳过题过滤） */
    private List<AnswerRenderItemDto> buildRenderItems(SurveyAnswer answer, SurveyVersion version) {
        List<VersionQuestionDto> questions = loadVersionQuestions(version);
        Map<Long, SurveyAnswerDetail> detailMap = new HashMap<>();
        for (SurveyAnswerDetail detail : detailMapper.selectList(Wrappers.<SurveyAnswerDetail>lambdaQuery()
            .eq(SurveyAnswerDetail::getAnswerId, answer.getId()))) {
            detailMap.put(detail.getQuestionId(), detail);
        }
        Set<Integer> skipped = new HashSet<>();
        Set<Integer> hidden = new HashSet<>();
        JsonNode pathNode = JsonSupport.parse(answer.getLogicPathJson());
        if (pathNode != null && pathNode.isObject()) {
            for (JsonNode n : pathNode.path("skippedNos")) {
                skipped.add(n.asInt());
            }
            for (JsonNode n : pathNode.path("hiddenNos")) {
                hidden.add(n.asInt());
            }
        }
        int lang = answer.getSubmitLang() == null ? 0 : answer.getSubmitLang();
        TextLocalizer localizer = (l, fallback) -> fallback;
        FileUrlSigner signer = fileUrlSignerProvider.getIfAvailable();
        RenderContext ctx = new RenderContext(lang, localizer, signer == null ? null : signer::sign);
        List<AnswerRenderItemDto> items = new ArrayList<>();
        for (VersionQuestionDto q : questions) {
            if (q.getQuestionNo() != null && (skipped.contains(q.getQuestionNo()) || hidden.contains(q.getQuestionNo()))) {
                continue;
            }
            int type = q.getQuestionType() == null ? 0 : q.getQuestionType();
            QuestionPayload payload = new QuestionPayload(type, q.getOptions(), q.getOptionsSchema(),
                q.getMinValue(), q.getMaxValue(), q.getTextMaxLength(), Integer.valueOf(1).equals(q.getRequired()),
                q.getRatingMode() == null ? 0 : q.getRatingMode());
            SurveyAnswerDetail stored = detailMap.get(q.getRelationId());
            AnswerValue value = stored == null ? null : new AnswerValue(stored.getAnswerOptions(),
                stored.getAnswerText(), stored.getRatingValue(), stored.getAnswerJson());
            AnswerRenderItemDto item = new AnswerRenderItemDto();
            item.setQuestionId(q.getRelationId());
            item.setQuestionNo(q.getQuestionNo());
            item.setQuestionType(type);
            item.setQuestionTitle(q.getQuestionTitle());
            item.setRequired(q.getRequired());
            item.setAnswered(stored == null ? 0 : 1);
            item.setRender(questionValidator.render(payload, value, ctx));
            items.add(item);
        }
        return items;
    }

    /**
     * 按查询条件检索答卷头列表（仅正常状态、未作废）
     */
    private List<SurveyAnswer> queryAnswerList(AnswerQueryDto query) {
        LambdaQueryWrapper<SurveyAnswer> lqw = buildQueryWrapper(query);
        lqw.ne(SurveyAnswer::getStatus, 2).orderByDesc(SurveyAnswer::getSubmitTime);
        return answerMapper.selectList(lqw);
    }

    /**
     * 业务标识脱敏（保留首尾各两位，中间以****替代）
     */
    private String maskBizKey(String value) {
        if (StringUtils.isBlank(value)) {
            return value;
        }
        if (value.length() <= 4) {
            return "*".repeat(value.length());
        }
        return value.substring(0, 2) + "****" + value.substring(value.length() - 2);
    }

    /**
     * 姓名脱敏（保留首字，其余以*替代）
     */
    private String maskName(String name) {
        if (StringUtils.isBlank(name) || name.length() <= 1) {
            return name;
        }
        return name.charAt(0) + "*".repeat(name.length() - 1);
    }

    // ---------- 内部辅助 ----------

    /**
     * 获取问卷实体，不存在或已删除时抛出异常
     */
    private SurveyInfo requirePublishedSurvey(Long surveyId) {
        SurveyInfo survey = surveyInfoMapper.selectById(surveyId);
        if (survey == null || SurveyStatusEnum.DELETED.getCode().equals(survey.getStatus())) {
            throw new ServiceException("问卷不存在");
        }
        return survey;
    }

    /**
     * 获取问卷当前生效版本并校验投放时间窗口
     */
    private SurveyVersion requireActiveVersion(SurveyInfo survey) {
        if (survey.getActiveVersionId() == null) {
            throw new ServiceException("问卷暂未发布");
        }
        SurveyVersion version = versionMapper.selectById(survey.getActiveVersionId());
        if (version == null || !VersionStatusEnum.ACTIVE.getCode().equals(version.getStatus())) {
            throw new ServiceException("问卷暂未发布");
        }
        Date now = new Date();
        if (version.getStartTime() != null && now.before(version.getStartTime())) {
            throw new ServiceException("问卷尚未开始");
        }
        if (version.getEndTime() != null && now.after(version.getEndTime())) {
            throw new ServiceException("问卷已结束");
        }
        return version;
    }

    /**
     * 获取当前登录用户，未登录时返回 null
     */
    private LoginUser currentLoginUser() {
        try {
            return LoginHelper.isLogin() ? LoginHelper.getLoginUser() : null;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 获取用户显示名（优先昵称，缺失时回退用户名）
     */
    private String displayName(LoginUser user) {
        if (user == null) {
            return null;
        }
        return StringUtils.isNotBlank(user.getNickname()) ? user.getNickname() : user.getUsername();
    }

    /**
     * 判断版本是否为完全匿名作答
     */
    private boolean isAnonymous(SurveyVersion version) {
        return Integer.valueOf(1).equals(version.getAnonymous())
            || (version.getAnonymityLevel() != null && version.getAnonymityLevel() == 1);
    }

    /**
     * 基于问卷ID与客户端IP派生匿名主体标识（哈希）
     */
    private String deriveAnonKey(Long surveyId, String clientIp) {
        return sha256Hex(ANON_SALT + ":" + surveyId + ":" + (clientIp == null ? "" : clientIp));
    }

    /**
     * 计算字符串的 SHA-256 摘要，空值返回 null
     */
    private String hash(String value) {
        return value == null ? null : sha256Hex(value);
    }

    /**
     * 计算字符串的 SHA-256 十六进制摘要
     */
    private String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new ServiceException("匿名标识计算失败");
        }
    }

    /**
     * 构造草稿唯一键（问卷 + 版本 + 作答主体）
     */
    private String draftKey(Long surveyId, Long versionId, Long userId, String anonKey, boolean anonymous) {
        String subject = anonymous ? "A:" + anonKey : "U:" + userId;
        return "S:" + surveyId + ":V:" + versionId + ":" + subject;
    }

    /**
     * 按作答主体删除草稿
     */
    private void deleteDraftInternal(Long surveyId, Long versionId, Long userId, String anonKey, boolean anonymous) {
        draftMapper.delete(Wrappers.<SurveyAnswerDraft>lambdaQuery()
            .eq(SurveyAnswerDraft::getDraftKey, draftKey(surveyId, versionId, userId, anonKey, anonymous)));
    }

    /**
     * 解析题目选项 JSON 中的选项键列表
     */
    private List<String> parseOptionKeys(String optionsJson) {
        List<String> keys = new ArrayList<>();
        JsonNode node = EngineJson.parse(optionsJson);
        if (node.isArray()) {
            for (JsonNode item : node) {
                if (item.isObject() && item.has("key")) {
                    keys.add(item.get("key").asText());
                } else if (item.isValueNode()) {
                    keys.add(item.asText());
                }
            }
        }
        return keys;
    }

    /**
     * 将作答明细 DTO 转换为引擎作答值
     */
    private AnswerValue toAnswerValue(AnswerItemDto item) {
        String options = null;
        if (item.getOptions() != null && !item.getOptions().isEmpty()) {
            try {
                options = JsonUtils.getObjectMapper().writeValueAsString(item.getOptions());
            } catch (Exception e) {
                throw new ServiceException("选项答案格式非法");
            }
        }
        String json = item.getJson() == null || item.getJson().isNull() ? null : item.getJson().toString();
        return new AnswerValue(options, item.getText(), item.getRatingValue(), json);
    }

    /**
     * 判断作答值是否非空（任一题型字段有内容）
     */
    private boolean hasAnswer(AnswerValue answer) {
        if (answer == null) {
            return false;
        }
        if (answer.rating() != null) {
            return true;
        }
        if (StringUtils.isNotBlank(answer.text())) {
            return true;
        }
        if (StringUtils.isNotBlank(answer.options())) {
            String options = answer.options().trim();
            if (!"[]".equals(options)) {
                return true;
            }
        }
        if (StringUtils.isNotBlank(answer.json())) {
            String json = answer.json().trim();
            return !"[]".equals(json) && !"{}".equals(json) && !"null".equals(json);
        }
        return false;
    }

    /**
     * 读取选项对应的分值，选项不存在时报错
     */
    private BigDecimal optionScore(String optionsJson, String key) {
        for (OptionItem item : QuestionSupport.parseOptions(optionsJson, true, true)) {
            if (item.key().equals(key)) {
                return item.score();
            }
        }
        throw new ServiceException("选项不存在: " + key);
    }

    /**
     * 按限制范围校验业务标识、流水号与批次号的必填与格式
     */
    private void validateBizKey(SurveyVersion version, AnswerSubmitDto dto) {
        int limitScope = version.getLimitScope() == null ? 1 : version.getLimitScope();
        if (limitScope == 3 && StringUtils.isBlank(dto.getBizKey())) {
            throw new ServiceException("业务标识不能为空");
        }
        if (limitScope == 4 && StringUtils.isBlank(dto.getBatchNo())) {
            throw new ServiceException("调查批次号不能为空");
        }
        validateCode(dto.getBizKey(), "业务标识");
        validateCode(dto.getBizSerial(), "流水号");
        validateCode(dto.getBatchNo(), "调查批次号");
    }

    /**
     * 校验业务编码格式（长度不超过64，仅允许字母、数字、下划线、短横线）
     */
    private void validateCode(String value, String label) {
        if (StringUtils.isBlank(value)) {
            return;
        }
        if (value.length() > 64 || !value.matches("[A-Za-z0-9_\\-]+")) {
            throw new ServiceException(label + "格式非法");
        }
    }

    /**
     * 构造一人一次唯一键（按限制策略拼接问卷、版本、批次与主体维度）
     */
    private String buildUniqueKey(SurveyVersion version, Long surveyId, AnswerSubmitDto dto,
                                  boolean anonymous, Long userId, String anonKey) {
        if (!Integer.valueOf(1).equals(version.getOneResponse())) {
            return null;
        }
        int limitScope = version.getLimitScope() == null ? 1 : version.getLimitScope();
        String subject = anonymous ? "A:" + anonKey : "U:" + userId;
        String key;
        switch (limitScope) {
            case 1 -> key = "S:" + surveyId + ":" + subject;
            case 2 -> key = "S:" + surveyId + ":V:" + version.getId() + ":" + subject;
            case 3 -> {
                if (StringUtils.isBlank(dto.getBizKey())) {
                    throw new ServiceException("业务标识不能为空");
                }
                String biz = (version.getBizKeyType() == null ? "" : version.getBizKeyType()) + ":" + dto.getBizKey()
                    + (StringUtils.isBlank(dto.getBizSerial()) ? "" : "#" + dto.getBizSerial());
                key = "S:" + surveyId + ":B:" + biz + ":" + subject;
            }
            case 4 -> key = "S:" + surveyId + ":BATCH:" + dto.getBatchNo() + ":" + subject;
            default -> throw new ServiceException("限制范围非法");
        }
        if (key.length() > 200) {
            throw new ServiceException("业务标识过长");
        }
        return key;
    }

    /**
     * 解析提交语言（为空或不受支持时回退默认语言）
     */
    private int resolveSubmitLang(SurveyVersion version, Integer submitLang) {
        int defaultLang = version.getDefaultLang() == null ? 0 : version.getDefaultLang();
        if (submitLang == null) {
            return defaultLang;
        }
        if (version.getSupportLangs() != null && version.getSupportLangs().contains(submitLang)) {
            return submitLang;
        }
        return defaultLang;
    }

    /**
     * 将逻辑路径计算结果序列化为 JSON 快照
     */
    private String buildLogicPathJson(LogicPathResult path) {
        ObjectMapper mapper = JsonUtils.getObjectMapper();
        ObjectNode node = mapper.createObjectNode();
        ArrayNode reached = node.putArray("reachedNos");
        path.reachedNos().forEach(reached::add);
        ArrayNode skipped = node.putArray("skippedNos");
        path.skippedNos().forEach(skipped::add);
        ArrayNode hidden = node.putArray("hiddenNos");
        path.hiddenNos().forEach(hidden::add);
        node.put("jumpEnded", path.jumpEnded());
        return node.toString();
    }

    /**
     * 加载版本题目列表并拼装题目库内容为 DTO
     */
    private List<VersionQuestionDto> loadVersionQuestions(SurveyVersion version) {
        List<SurveyVersionQuestion> relations = relationMapper.selectList(
            Wrappers.<SurveyVersionQuestion>lambdaQuery()
                .eq(SurveyVersionQuestion::getVersionId, version.getId())
                .eq(SurveyVersionQuestion::getEnable, QuestionEnableEnum.ENABLED.getCode())
                .orderByAsc(SurveyVersionQuestion::getQuestionNo));
        Map<Long, Question> questionMap = new HashMap<>();
        if (!relations.isEmpty()) {
            Set<Long> ids = new HashSet<>();
            relations.forEach(r -> ids.add(r.getQuestionId()));
            questionMapper.selectBatchIds(ids).forEach(q -> questionMap.put(q.getId(), q));
        }
        List<VersionQuestionDto> result = new ArrayList<>();
        for (SurveyVersionQuestion relation : relations) {
            Question q = questionMap.get(relation.getQuestionId());
            if (q == null) {
                continue;
            }
            VersionQuestionDto dto = new VersionQuestionDto();
            dto.setRelationId(relation.getId());
            dto.setQuestionId(relation.getQuestionId());
            dto.setQuestionNo(relation.getQuestionNo());
            dto.setQuestionCode(relation.getQuestionCode());
            dto.setRequired(relation.getRequired());
            dto.setRuleJson(relation.getRuleJson());
            dto.setLogicFlag(relation.getLogicFlag());
            dto.setReminderText(relation.getReminderText());
            dto.setRelatedDepts(relation.getRelatedDepts());
            dto.setDeptId(relation.getDeptId());
            dto.setDeptName(relation.getDeptName());
            dto.setSortOrder(relation.getSortOrder());
            dto.setEnable(relation.getEnable());
            dto.setQuestionType(q.getQuestionType());
            dto.setRatingMode(q.getRatingMode());
            dto.setLang(q.getLang());
            dto.setQuestionTitle(q.getQuestionTitle());
            dto.setQuestionText(q.getQuestionText());
            dto.setFillHint(q.getFillHint());
            dto.setOptions(q.getOptions());
            dto.setOptionsSchema(q.getOptionsSchema());
            dto.setTextMaxLength(q.getTextMaxLength());
            dto.setMinValue(q.getMinValue());
            dto.setMaxValue(q.getMaxValue());
            result.add(dto);
        }
        return result;
    }

    /**
     * 加载版本逻辑规则并转为 DTO 列表
     */
    private List<LogicRuleDto> loadLogicRules(Long versionId) {
        List<LogicRuleDto> rules = new ArrayList<>();
        for (SurveyLogicRule rule : logicRuleMapper.selectList(Wrappers.<SurveyLogicRule>lambdaQuery()
            .eq(SurveyLogicRule::getVersionId, versionId)
            .orderByAsc(SurveyLogicRule::getRuleType)
            .orderByAsc(SurveyLogicRule::getSrcQuestionNo)
            .orderByAsc(SurveyLogicRule::getId))) {
            LogicRuleDto dto = new LogicRuleDto();
            dto.setId(rule.getId());
            dto.setSurveyId(rule.getSurveyId());
            dto.setVersionId(rule.getVersionId());
            dto.setVersionNo(rule.getVersionNo());
            dto.setRuleType(rule.getRuleType());
            dto.setRuleName(rule.getRuleName());
            dto.setSrcQuestionId(rule.getSrcQuestionId());
            dto.setSrcQuestionNo(rule.getSrcQuestionNo());
            dto.setSrcOptionKeys(rule.getSrcOptionKeys());
            dto.setTargetQuestionId(rule.getTargetQuestionId());
            dto.setTargetQuestionNo(rule.getTargetQuestionNo());
            dto.setJumpEndFlag(rule.getJumpEndFlag());
            rules.add(dto);
        }
        return rules;
    }

    /**
     * 答卷实体转 DTO
     */
    private SurveyAnswerDto toDto(SurveyAnswer entity) {
        SurveyAnswerDto dto = new SurveyAnswerDto();
        dto.setId(entity.getId());
        dto.setSurveyId(entity.getSurveyId());
        dto.setVersionId(entity.getVersionId());
        dto.setVersionNo(entity.getVersionNo());
        dto.setUserId(entity.getUserId());
        dto.setUserName(entity.getUserName());
        dto.setDeptId(entity.getDeptId());
        dto.setDeptName(entity.getDeptName());
        dto.setVisitDeptId(entity.getVisitDeptId());
        dto.setVisitDeptName(entity.getVisitDeptName());
        dto.setVisitType(entity.getVisitType());
        dto.setAnonKey(entity.getAnonKey());
        dto.setBizKey(entity.getBizKey());
        dto.setBizSerial(entity.getBizSerial());
        dto.setBatchNo(entity.getBatchNo());
        dto.setRevision(entity.getRevision());
        dto.setStatus(entity.getStatus());
        dto.setSubmitTime(entity.getSubmitTime());
        dto.setDurationSeconds(entity.getDurationSeconds());
        dto.setRatingCount(entity.getRatingCount());
        dto.setUserScore(entity.getUserScore());
        dto.setFullScore(entity.getFullScore());
        dto.setScoreRate(entity.getScoreRate());
        dto.setSatisfactionScore(entity.getSatisfactionScore());
        dto.setLogicPathJson(entity.getLogicPathJson());
        dto.setClientIp(entity.getClientIp());
        dto.setCreateTime(entity.getCreateTime());
        dto.setEnable(entity.getEnable());
        dto.setDeliveryId(entity.getDeliveryId());
        dto.setChannelCode(entity.getChannelCode());
        dto.setAnonymityLevel(entity.getAnonymityLevel());
        dto.setPool(entity.getPool());
        dto.setValidFlag(entity.getValidFlag());
        dto.setInvalidReason(entity.getInvalidReason());
        dto.setDeviceHash(entity.getDeviceHash());
        dto.setProcessFlag(entity.getProcessFlag());
        dto.setProcessorId(entity.getProcessorId());
        dto.setProcessTime(entity.getProcessTime());
        dto.setSubmitLang(entity.getSubmitLang());
        return dto;
    }
}
