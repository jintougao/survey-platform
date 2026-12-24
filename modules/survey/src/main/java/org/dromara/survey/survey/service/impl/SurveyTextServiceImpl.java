package org.dromara.survey.survey.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.survey.support.utils.JsonSupport;
import org.dromara.survey.support.utils.SurveyAuditHelper;
import org.dromara.survey.survey.domain.Question;
import org.dromara.survey.survey.domain.QuestionText;
import org.dromara.survey.survey.domain.SurveyText;
import org.dromara.survey.survey.domain.dto.MissingTranslationDto;
import org.dromara.survey.survey.domain.dto.SurveyTextDto;
import org.dromara.survey.survey.domain.dto.SurveyVersionDto;
import org.dromara.survey.survey.domain.dto.VersionQuestionDto;
import org.dromara.survey.survey.domain.enums.QuestionTextField;
import org.dromara.survey.survey.domain.enums.SurveyLangEnum;
import org.dromara.survey.survey.mapper.QuestionTextMapper;
import org.dromara.survey.survey.mapper.SurveyTextMapper;
import org.dromara.survey.survey.service.ISurveyQuestionService;
import org.dromara.survey.survey.service.ISurveyTextService;
import org.dromara.survey.survey.service.ISurveyVersionService;
import org.dromara.survey.survey.support.QuestionCowSupport;
import org.dromara.survey.survey.support.QuestionDefinitionValidator;
import org.dromara.survey.survey.support.QuestionSchemaLabelSupport;
import org.dromara.survey.survey.support.TranslationCompletenessChecker;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 版本多语言文本服务实现（文本域：survey_text / question_text，统一视图 bizType 1..8）
 * <p>题目级译文写 question_text（按 question_id 共享），版本级文案写 survey_text（随版本冻结）。</p>
 */
@Service
@RequiredArgsConstructor
public class SurveyTextServiceImpl implements ISurveyTextService {

    private static final int TRANSLATE_CONFIRMED = 2;

    private final ISurveyVersionService versionService;
    private final ISurveyQuestionService questionService;
    private final QuestionTextMapper questionTextMapper;
    private final SurveyTextMapper surveyTextMapper;
    private final QuestionCowSupport cowSupport;
    private final TranslationCompletenessChecker completenessChecker;

    /**
     * 查询版本全部翻译（统一视图：版本级 survey_text + 题目库级 question_text 按关系行合成）
     */
    @Override
    public List<SurveyTextDto> listTexts(Long versionId) {
        SurveyVersionDto version = versionService.getVersion(versionId);
        List<VersionQuestionDto> questions = questionService.listVersionQuestions(versionId, false);
        int defaultLang = version.getDefaultLang() == null ? 0 : version.getDefaultLang();
        Map<String, SurveyTextDto> rows = new LinkedHashMap<>();

        // 1. 源语言字段合成行
        putSource(rows, 1, version.getSurveyId(), null, "title", defaultLang, version.getTitle());
        putSource(rows, 2, version.getSurveyId(), null, "description", defaultLang, version.getDescription());
        for (VersionQuestionDto question : questions) {
            int sourceLang = question.getLang() == null ? 0 : question.getLang();
            putSource(rows, 4, question.getRelationId(), null, "question_title", sourceLang, question.getQuestionTitle());
            putSource(rows, 3, question.getRelationId(), null, "question_text", sourceLang, question.getQuestionText());
            putSource(rows, 6, question.getRelationId(), null, "fill_hint", sourceLang, question.getFillHint());
            putSource(rows, 6, question.getRelationId(), null, "reminder_text", defaultLang, question.getReminderText());
            if (StringUtils.isNotBlank(question.getOptions())) {
                JsonNode options = JsonSupport.parse(question.getOptions());
                if (options != null && options.isArray()) {
                    for (JsonNode option : options) {
                        if (option != null && option.has("key")) {
                            String key = option.get("key").asText();
                            putSource(rows, 5, question.getRelationId(), key, "label", sourceLang,
                                option.has("label") ? option.get("label").asText() : null);
                        }
                    }
                }
            }
        }
        // 2. 版本级译文（survey_text）
        for (SurveyText text : surveyTextMapper.selectList(Wrappers.<SurveyText>lambdaQuery()
            .eq(SurveyText::getVersionId, versionId))) {
            rows.put(key(text.getBizType(), text.getBizId(), text.getOptionKey(), text.getField(), text.getLang()),
                toDto(text.getBizType(), text.getBizId(), text.getOptionKey(), text.getField(),
                    text.getLang(), text.getText(), text.getTranslateStatus()));
        }
        // 3. 题目库译文（question_text）按关系行合成
        if (!questions.isEmpty()) {
            // 同一题目库题目可能被多个关系行复用，需按关系行逐一合成
            Map<Long, List<Long>> relationIdsByQuestion = new HashMap<>();
            for (VersionQuestionDto question : questions) {
                relationIdsByQuestion.computeIfAbsent(question.getQuestionId(), k -> new ArrayList<>())
                    .add(question.getRelationId());
            }
            for (QuestionText text : questionTextMapper.selectList(Wrappers.<QuestionText>lambdaQuery()
                .in(QuestionText::getQuestionId, relationIdsByQuestion.keySet()))) {
                Integer bizType = bizTypeOfQuestionField(text.getField());
                if (bizType == null) {
                    continue;
                }
                List<Long> relationIds = relationIdsByQuestion.get(text.getQuestionId());
                if (relationIds == null) {
                    continue;
                }
                for (Long relationId : relationIds) {
                    rows.put(key(bizType, relationId, text.getOptionKey(), text.getField(), text.getLang()),
                        toDto(bizType, relationId, text.getOptionKey(), text.getField(),
                            text.getLang(), text.getText(), text.getTranslateStatus()));
                }
            }
        }
        List<SurveyTextDto> result = new ArrayList<>(rows.values());
        // 按业务类型/对象/语言/选项键/字段稳定排序
        result.sort(Comparator
            .comparing((SurveyTextDto t) -> t.getBizType() == null ? 0 : t.getBizType())
            .thenComparing(t -> t.getBizId() == null ? 0L : t.getBizId())
            .thenComparing(t -> t.getLang() == null ? 0 : t.getLang())
            .thenComparing(t -> t.getOptionKey() == null ? "" : t.getOptionKey())
            .thenComparing(t -> t.getField() == null ? "" : t.getField()));
        return result;
    }

    /**
     * 批量保存/更新翻译（仅草稿/已驳回版本可写；按 bizType 路由到 question_text / survey_text）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveTexts(Long versionId, List<SurveyTextDto> texts) {
        // 仅草稿/已驳回版本可写
        SurveyVersionDto version = versionService.getEditableVersion(versionId);
        if (texts == null || texts.isEmpty()) {
            return;
        }
        for (SurveyTextDto item : texts) {
            if (item == null) {
                continue;
            }
            // 逐条校验语言、bizType、字段与翻译状态
            SurveyLangEnum.of(item.getLang());
            if (item.getBizType() == null || item.getBizType() < 1 || item.getBizType() > 8) {
                throw new ServiceException("bizType 非法");
            }
            String field = item.getField();
            if (StringUtils.isBlank(field)) {
                throw new ServiceException("field 不能为空");
            }
            String optionKey = item.getOptionKey() == null ? "" : item.getOptionKey();
            int status = item.getTranslateStatus() == null ? TRANSLATE_CONFIRMED : item.getTranslateStatus();
            if (status < 0 || status > TRANSLATE_CONFIRMED) {
                throw new ServiceException("翻译状态非法");
            }
            int bizType = item.getBizType();
            // 题目级（bizType 3/4/5 及 6 的题目字段）路由到 question_text
            boolean questionLevel = bizType == 3 || bizType == 4 || bizType == 5
                || (bizType == 6 && ("fill_hint".equals(field) || "schema_label".equals(field)));
            if (questionLevel) {
                VersionQuestionDto relation = item.getBizId() == null ? null
                    : questionService.findVersionQuestion(versionId, item.getBizId(), true);
                if (relation == null) {
                    throw new ServiceException("版本题目不存在: " + item.getBizId());
                }
                String qField = switch (bizType) {
                    case 3 -> "question_text";
                    case 4 -> "question_title";
                    case 5 -> "label";
                    default -> field;
                };
                int sourceLang = relation.getLang() == null ? 0 : relation.getLang();
                if (item.getLang().equals(sourceLang)) {
                    // 源语言基础字段由题目库行承载，译文接口忽略（兼容 GET/PUT 全量回传）
                    continue;
                }
                validateQuestionTextKey(relation, item.getLang(), qField, optionKey);
                upsertQuestionTextWithCow(versionId, relation, item.getLang(), qField, optionKey, item.getText(), status);
            } else {
                // 版本级（标题/描述/版本级文案）路由到 survey_text
                Long bizId = item.getBizId();
                if (bizType == 1 || bizType == 2) {
                    bizId = version.getSurveyId();
                } else if (bizType == 7 || bizType == 8) {
                    bizId = versionId;
                } else if (bizType == 6) {
                    if (bizId == null) {
                        bizId = 0L;
                    }
                    if (bizId != 0L && questionService.findVersionQuestion(versionId, bizId, false) == null) {
                        throw new ServiceException("版本题目不存在: " + bizId);
                    }
                }
                upsertSurveyText(version, bizType, bizId, optionKey, field, item.getLang(), item.getText(), status);
            }
        }
    }

    /**
     * 保存版本语言配置（强制题目译文完整性校验）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveLangs(Long versionId, Integer defaultLang, List<Integer> supportLangs) {
        versionService.getEditableVersion(versionId);
        // 默认语言与支持语言须为合法枚举，且支持语言包含默认语言
        SurveyLangEnum.of(defaultLang);
        if (supportLangs == null || supportLangs.isEmpty()) {
            throw new ServiceException("支持语言不能为空");
        }
        Set<Integer> langs = new LinkedHashSet<>();
        for (Integer lang : supportLangs) {
            SurveyLangEnum.of(lang);
            langs.add(lang);
        }
        if (!langs.contains(defaultLang)) {
            throw new ServiceException("支持语言必须包含默认语言");
        }
        // 校验题目译文完整性后落库
        completenessChecker.validate(versionId, langs);
        versionService.updateLangs(versionId, defaultLang, new ArrayList<>(langs));
    }

    /**
     * 预检题目译文完整性（langs 为空时取版本语言集合），返回缺失明细
     */
    @Override
    public List<MissingTranslationDto> validate(Long versionId, List<Integer> langs) {
        SurveyVersionDto version = versionService.getVersion(versionId);
        // 未指定语言时取版本语言集合（supportLangs ∪ defaultLang）
        Set<Integer> targetLangs = new LinkedHashSet<>();
        if (langs == null || langs.isEmpty()) {
            if (version.getSupportLangs() != null) {
                targetLangs.addAll(version.getSupportLangs());
            }
            if (version.getDefaultLang() != null) {
                targetLangs.add(version.getDefaultLang());
            }
        } else {
            for (Integer lang : langs) {
                SurveyLangEnum.of(lang);
                targetLangs.add(lang);
            }
        }
        List<VersionQuestionDto> questions = questionService.listVersionQuestions(versionId, false);
        if (questions.isEmpty() || targetLangs.isEmpty()) {
            return List.of();
        }
        Set<Long> questionIds = new HashSet<>();
        questions.forEach(q -> questionIds.add(q.getQuestionId()));
        // 收集已确认且非空的题目译文键（lang|field|optionKey）
        Map<Long, Set<String>> valid = new HashMap<>();
        for (QuestionText text : questionTextMapper.selectList(Wrappers.<QuestionText>lambdaQuery()
            .in(QuestionText::getQuestionId, questionIds))) {
            if (text.getTranslateStatus() != null && text.getTranslateStatus() == TRANSLATE_CONFIRMED
                && StringUtils.isNotBlank(text.getText())) {
                valid.computeIfAbsent(text.getQuestionId(), k -> new HashSet<>())
                    .add(text.getLang() + "|" + text.getField() + "|"
                        + (text.getOptionKey() == null ? "" : text.getOptionKey()));
            }
        }
        List<MissingTranslationDto> missing = new ArrayList<>();
        // 逐题逐语言检查标题/内容/提示/选项/题型标签译文缺失
        for (VersionQuestionDto question : questions) {
            int sourceLang = question.getLang() == null ? 0 : question.getLang();
            for (Integer lang : targetLangs) {
                if (lang == sourceLang) {
                    continue;
                }
                Set<String> keys = valid.getOrDefault(question.getQuestionId(), Set.of());
                addMissing(missing, keys, question, lang, "question_title", "", question.getQuestionTitle());
                if (StringUtils.isNotBlank(question.getQuestionText())) {
                    addMissing(missing, keys, question, lang, "question_text", "", question.getQuestionTitle());
                }
                if (StringUtils.isNotBlank(question.getFillHint())) {
                    addMissing(missing, keys, question, lang, "fill_hint", "", question.getQuestionTitle());
                }
                if (StringUtils.isNotBlank(question.getOptions())) {
                    JsonNode options = JsonSupport.parse(question.getOptions());
                    if (options != null && options.isArray()) {
                        for (JsonNode option : options) {
                            if (option != null && option.has("key")) {
                                String key = option.get("key").asText();
                                addMissing(missing, keys, question, lang, "label", key, question.getQuestionTitle());
                            }
                        }
                    }
                }
                for (String schemaKey : QuestionSchemaLabelSupport.schemaLabelKeys(
                    question.getQuestionType(), question.getOptionsSchema())) {
                    addMissing(missing, keys, question, lang, "schema_label", schemaKey, question.getQuestionTitle());
                }
            }
        }
        return missing;
    }

    /**
     * 校验版本题目译文完整性（缺失时抛出业务异常）
     */
    @Override
    public void assertTranslationsComplete(Long versionId, Collection<Integer> langs) {
        completenessChecker.validate(versionId, langs);
    }

    /**
     * 记录一条缺失译文明细
     */
    private void addMissing(List<MissingTranslationDto> missing, Set<String> keys, VersionQuestionDto question,
                            Integer lang, String field, String optionKey, String title) {
        if (!keys.contains(lang + "|" + field + "|" + optionKey)) {
            missing.add(new MissingTranslationDto(question.getQuestionId(), question.getQuestionNo(), title, field, optionKey, lang));
        }
    }

    /**
     * 题目译文定位键与语言校验（§3.5.3 / §5.1.4）
     */
    private void validateQuestionTextKey(VersionQuestionDto question, Integer lang, String field, String optionKey) {
        // label 定位键须在选项 key 集合内，schema_label 须在题型标签键内，其他字段定位键必须为空
        QuestionTextField textField = QuestionTextField.of(field);
        int sourceLang = question.getLang() == null ? 0 : question.getLang();
        if (lang.equals(sourceLang)) {
            throw new ServiceException("源语言无需维护译文");
        }
        if (textField == QuestionTextField.LABEL) {
            Set<String> allowed = QuestionDefinitionValidator.optionKeys(JsonSupport.parse(question.getOptions()));
            if (!allowed.contains(optionKey)) {
                throw new ServiceException("选项文案的定位键非法: " + optionKey);
            }
        } else if (textField == QuestionTextField.SCHEMA_LABEL) {
            Set<String> allowed = QuestionSchemaLabelSupport.schemaLabelKeys(
                question.getQuestionType(), question.getOptionsSchema());
            if (!allowed.contains(optionKey)) {
                throw new ServiceException("题型文案的定位键非法: " + optionKey);
            }
        } else if (StringUtils.isNotBlank(optionKey)) {
            throw new ServiceException("翻译定位键必须为空: " + optionKey);
        }
    }

    /**
     * 题目库译文写入（含写时复制）：
     * <ul>
     *     <li>修改/删除既有有效译文（translate_status=2 且非空）且题目被引用（refcount≥1）→ 题目 COW：
     *     新建题目行 + 整行复制译文 + 重绑当前版本全部引用该题目的关系行，然后在新题目行上写；</li>
     *     <li>纯追加新语言/新字段译文（未触碰既有有效译文）或 refcount=0 → 原地新增/更新；</li>
     * </ul>
     */
    private void upsertQuestionTextWithCow(Long versionId, VersionQuestionDto relation, Integer lang,
                                           String field, String optionKey, String text, int status) {
        Long questionId = relation.getQuestionId();
        List<QuestionText> rows = cowSupport.listTexts(questionId);
        QuestionText target = findText(rows, lang, field, optionKey);
        boolean modifyingEffective = target != null && isEffective(target)
            && (!Objects.equals(text, target.getText()) || status != target.getTranslateStatus());
        // 仅当修改/删除既有有效译文且题目仍被引用时触发题目级写时复制
        if (modifyingEffective && cowSupport.countReferences(questionId) >= 1) {
            // 写时复制：新建题目行、重绑当前版本关系行、回收旧题目行后在新题目行写译文
            Long newQuestionId = cowSupport.forkQuestion(questionId);
            cowSupport.rebindVersionQuestions(versionId, questionId, newQuestionId);
            cowSupport.deleteUnreferencedQuestions(List.of(questionId));
            questionId = newQuestionId;
            rows = cowSupport.listTexts(questionId);
        }
        upsertQuestionText(rows, questionId, lang, field, optionKey, text, status);
    }

    /**
     * 判断译文行是否为有效译文（已确认且内容非空）
     */
    private boolean isEffective(QuestionText text) {
        return text.getTranslateStatus() != null && text.getTranslateStatus() == TRANSLATE_CONFIRMED
            && StringUtils.isNotBlank(text.getText());
    }

    /**
     * 按语言、字段与选项键查找译文行
     */
    private QuestionText findText(List<QuestionText> rows, Integer lang, String field, String optionKey) {
        for (QuestionText item : rows) {
            if (Objects.equals(item.getLang(), lang) && Objects.equals(item.getField(), field)
                && optionKey.equals(item.getOptionKey() == null ? "" : item.getOptionKey())) {
                return item;
            }
        }
        return null;
    }

    /**
     * 新增或更新题目库译文行
     */
    private void upsertQuestionText(List<QuestionText> rows, Long questionId, Integer lang, String field,
                                    String optionKey, String text, int status) {
        QuestionText target = findText(rows, lang, field, optionKey);
        if (target == null) {
            target = new QuestionText();
            target.setQuestionId(questionId);
            target.setLang(lang);
            target.setField(field);
            target.setOptionKey(optionKey);
            target.setText(text);
            target.setTranslateStatus(status);
            SurveyAuditHelper.fillCreate(target);
            questionTextMapper.insert(target);
        } else {
            target.setText(text);
            target.setTranslateStatus(status);
            SurveyAuditHelper.fillUpdate(target);
            questionTextMapper.updateById(target);
        }
    }

    /**
     * 新增或更新版本级冻结译文行
     */
    private void upsertSurveyText(SurveyVersionDto version, int bizType, Long bizId, String optionKey,
                                  String field, Integer lang, String text, int status) {
        // 按版本+字段+语言定位既有行，optionKey 为空按空串匹配
        List<SurveyText> existing = surveyTextMapper.selectList(Wrappers.<SurveyText>lambdaQuery()
            .eq(SurveyText::getVersionId, version.getId())
            .eq(SurveyText::getBizType, bizType)
            .eq(SurveyText::getBizId, bizId)
            .eq(SurveyText::getField, field)
            .eq(SurveyText::getLang, lang));
        SurveyText target = null;
        for (SurveyText item : existing) {
            String key = item.getOptionKey() == null ? "" : item.getOptionKey();
            if (optionKey.equals(key)) {
                target = item;
                break;
            }
        }
        if (target == null) {
            target = new SurveyText();
            target.setSurveyId(version.getSurveyId());
            target.setVersionId(version.getId());
            target.setBizType(bizType);
            target.setBizId(bizId);
            target.setOptionKey(optionKey);
            target.setField(field);
            target.setLang(lang);
            target.setText(text);
            target.setTranslateStatus(status);
            SurveyAuditHelper.fillCreate(target);
            surveyTextMapper.insert(target);
        } else {
            target.setText(text);
            target.setTranslateStatus(status);
            target.setOptionKey(optionKey);
            SurveyAuditHelper.fillUpdate(target);
            surveyTextMapper.updateById(target);
        }
    }

    /**
     * 题目库译文字段映射到统一视图 bizType
     */
    private Integer bizTypeOfQuestionField(String field) {
        if (field == null) {
            return null;
        }
        return switch (field) {
            case "question_text" -> 3;
            case "question_title" -> 4;
            case "label" -> 5;
            case "fill_hint", "schema_label" -> 6;
            default -> null;
        };
    }

    /**
     * 将源语言文案写入统一视图结果集
     */
    private void putSource(Map<String, SurveyTextDto> rows, int bizType, Long bizId, String optionKey,
                           String field, Integer lang, String text) {
        if (StringUtils.isBlank(text)) {
            return;
        }
        String key = key(bizType, bizId, optionKey, field, lang);
        rows.put(key, toDto(bizType, bizId, optionKey, field, lang, text, TRANSLATE_CONFIRMED));
    }

    /**
     * 构造统一视图译文的去重键
     */
    private String key(Integer bizType, Long bizId, String optionKey, String field, Integer lang) {
        return bizType + "|" + bizId + "|" + (optionKey == null ? "" : optionKey) + "|" + field + "|" + lang;
    }

    /**
     * 构造统一视图译文 DTO
     */
    private SurveyTextDto toDto(Integer bizType, Long bizId, String optionKey, String field,
                                Integer lang, String text, Integer translateStatus) {
        SurveyTextDto dto = new SurveyTextDto();
        dto.setBizType(bizType);
        dto.setBizId(bizId);
        dto.setOptionKey(optionKey == null ? "" : optionKey);
        dto.setField(field);
        dto.setLang(lang);
        dto.setText(text);
        dto.setTranslateStatus(translateStatus);
        return dto;
    }

    /**
     * 清空版本级文案（survey_text）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void clearVersionTexts(Long versionId) {
        surveyTextMapper.delete(Wrappers.<SurveyText>lambdaQuery().eq(SurveyText::getVersionId, versionId));
    }

    /**
     * 深拷贝源版本级文案到目标版本，并按新旧关系行ID重映射 biz_id
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void copyVersionTexts(Long sourceVersionId, Long targetVersionId, Long surveyId,
                                 Map<Long, Long> relationIdMap) {
        List<SurveyText> sourceTexts = surveyTextMapper.selectList(
            Wrappers.<SurveyText>lambdaQuery().eq(SurveyText::getVersionId, sourceVersionId));
        // 按 bizType 重映射 bizId 后深拷贝版本级文案
        for (SurveyText sourceText : sourceTexts) {
            SurveyText copied = new SurveyText();
            org.springframework.beans.BeanUtils.copyProperties(sourceText, copied);
            copied.setId(null);
            copied.setSurveyId(surveyId);
            copied.setVersionId(targetVersionId);
            int bizType = sourceText.getBizType() == null ? 0 : sourceText.getBizType();
            if (bizType == 1 || bizType == 2) {
                copied.setBizId(surveyId);
            } else if (bizType == 7 || bizType == 8) {
                copied.setBizId(targetVersionId);
            } else if (bizType == 6) {
                Long mapped = sourceText.getBizId() == null ? null : relationIdMap.get(sourceText.getBizId());
                if (mapped == null) {
                    // biz_type=6 引用的是被删除/不存在的关系行，跳过脏数据
                    continue;
                }
                copied.setBizId(mapped);
            } else {
                continue;
            }
            SurveyAuditHelper.fillCreate(copied);
            surveyTextMapper.insert(copied);
        }
    }

    /**
     * 彻底删除问卷下全部版本级文案（survey_text）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteBySurvey(Long surveyId) {
        surveyTextMapper.delete(Wrappers.<SurveyText>lambdaQuery().eq(SurveyText::getSurveyId, surveyId));
    }
}
