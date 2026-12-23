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
import org.dromara.survey.survey.domain.SurveyVersion;
import org.dromara.survey.survey.domain.SurveyVersionQuestion;
import org.dromara.survey.survey.domain.enums.QuestionEnableEnum;
import org.dromara.survey.survey.domain.enums.QuestionTextField;
import org.dromara.survey.survey.domain.enums.SurveyLangEnum;
import org.dromara.survey.survey.domain.enums.VersionStatusEnum;
import org.dromara.survey.survey.mapper.QuestionMapper;
import org.dromara.survey.survey.mapper.QuestionTextMapper;
import org.dromara.survey.survey.mapper.SurveyTextMapper;
import org.dromara.survey.survey.mapper.SurveyVersionMapper;
import org.dromara.survey.survey.mapper.SurveyVersionQuestionMapper;
import org.dromara.survey.survey.service.ISurveyTextService;
import org.dromara.survey.survey.domain.dto.MissingTranslationDto;
import org.dromara.survey.survey.domain.dto.SurveyTextDto;
import org.dromara.survey.survey.support.QuestionCowSupport;
import org.dromara.survey.survey.support.QuestionDefinitionValidator;
import org.dromara.survey.survey.support.QuestionSchemaLabelSupport;
import org.dromara.survey.survey.support.TranslationCompletenessChecker;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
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
 * 版本多语言文本服务实现（统一视图 bizType 1..8）
 * <p>题目级译文写 question_text（按 question_id 共享），版本级文案写 survey_text（随版本冻结）。</p>
 */
@Service
@RequiredArgsConstructor
public class SurveyTextServiceImpl implements ISurveyTextService {

    private static final int TRANSLATE_CONFIRMED = 2;

    private final SurveyVersionMapper versionMapper;
    private final SurveyVersionQuestionMapper relationMapper;
    private final QuestionMapper questionMapper;
    private final QuestionTextMapper questionTextMapper;
    private final SurveyTextMapper surveyTextMapper;
    private final QuestionCowSupport cowSupport;
    private final TranslationCompletenessChecker completenessChecker;

    /**
     * 查询版本全部翻译（统一视图：版本级 survey_text + 题目库级 question_text 按关系行合成）
     */
    @Override
    public List<SurveyTextDto> listTexts(Long versionId) {
        SurveyVersion version = requireVersion(versionId);
        List<SurveyVersionQuestion> relations = relationMapper.selectList(
            Wrappers.<SurveyVersionQuestion>lambdaQuery()
                .eq(SurveyVersionQuestion::getVersionId, versionId)
                .eq(SurveyVersionQuestion::getEnable, QuestionEnableEnum.ENABLED.getCode())
                .orderByAsc(SurveyVersionQuestion::getQuestionNo));
        Map<Long, Question> questionMap = new HashMap<>();
        if (!relations.isEmpty()) {
            Set<Long> qids = new HashSet<>();
            relations.forEach(r -> qids.add(r.getQuestionId()));
            questionMapper.selectBatchIds(qids).forEach(q -> questionMap.put(q.getId(), q));
        }
        int defaultLang = version.getDefaultLang() == null ? 0 : version.getDefaultLang();
        Map<String, SurveyTextDto> rows = new LinkedHashMap<>();

        // 1. 源语言字段合成行
        putSource(rows, 1, version.getSurveyId(), null, "title", defaultLang, version.getTitle());
        putSource(rows, 2, version.getSurveyId(), null, "description", defaultLang, version.getDescription());
        for (SurveyVersionQuestion relation : relations) {
            Question question = questionMap.get(relation.getQuestionId());
            if (question == null) {
                continue;
            }
            int sourceLang = question.getLang() == null ? 0 : question.getLang();
            putSource(rows, 4, relation.getId(), null, "question_title", sourceLang, question.getQuestionTitle());
            putSource(rows, 3, relation.getId(), null, "question_text", sourceLang, question.getQuestionText());
            putSource(rows, 6, relation.getId(), null, "fill_hint", sourceLang, question.getFillHint());
            putSource(rows, 6, relation.getId(), null, "reminder_text", defaultLang, relation.getReminderText());
            if (StringUtils.isNotBlank(question.getOptions())) {
                JsonNode options = JsonSupport.parse(question.getOptions());
                if (options != null && options.isArray()) {
                    for (JsonNode option : options) {
                        if (option != null && option.has("key")) {
                            String key = option.get("key").asText();
                            putSource(rows, 5, relation.getId(), key, "label", sourceLang,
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
        if (!questionMap.isEmpty()) {
            Map<Long, List<SurveyVersionQuestion>> relationByQuestion = new HashMap<>();
            for (SurveyVersionQuestion relation : relations) {
                relationByQuestion.computeIfAbsent(relation.getQuestionId(), k -> new ArrayList<>()).add(relation);
            }
            for (QuestionText text : questionTextMapper.selectList(Wrappers.<QuestionText>lambdaQuery()
                .in(QuestionText::getQuestionId, questionMap.keySet()))) {
                Integer bizType = bizTypeOfQuestionField(text.getField());
                if (bizType == null) {
                    continue;
                }
                List<SurveyVersionQuestion> rs = relationByQuestion.get(text.getQuestionId());
                if (rs == null) {
                    continue;
                }
                for (SurveyVersionQuestion relation : rs) {
                    rows.put(key(bizType, relation.getId(), text.getOptionKey(), text.getField(), text.getLang()),
                        toDto(bizType, relation.getId(), text.getOptionKey(), text.getField(),
                            text.getLang(), text.getText(), text.getTranslateStatus()));
                }
            }
        }
        List<SurveyTextDto> result = new ArrayList<>(rows.values());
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
        SurveyVersion version = requireEditableVersion(versionId);
        if (texts == null || texts.isEmpty()) {
            return;
        }
        for (SurveyTextDto item : texts) {
            if (item == null) {
                continue;
            }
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
            boolean questionLevel = bizType == 3 || bizType == 4 || bizType == 5
                || (bizType == 6 && ("fill_hint".equals(field) || "schema_label".equals(field)));
            if (questionLevel) {
                SurveyVersionQuestion relation = item.getBizId() == null ? null : relationMapper.selectById(item.getBizId());
                if (relation == null || !versionId.equals(relation.getVersionId())
                    || !QuestionEnableEnum.ENABLED.getCode().equals(relation.getEnable())) {
                    throw new ServiceException("版本题目不存在: " + item.getBizId());
                }
                String qField = switch (bizType) {
                    case 3 -> "question_text";
                    case 4 -> "question_title";
                    case 5 -> "label";
                    default -> field;
                };
                Question question = questionMapper.selectById(relation.getQuestionId());
                if (question == null) {
                    throw new ServiceException("题目内容不存在");
                }
                int sourceLang = question.getLang() == null ? 0 : question.getLang();
                if (item.getLang().equals(sourceLang)) {
                    // 源语言基础字段由题目库行承载，译文接口忽略（兼容 GET/PUT 全量回传）
                    continue;
                }
                validateQuestionTextKey(question, item.getLang(), qField, optionKey);
                upsertQuestionTextWithCow(versionId, relation, item.getLang(), qField, optionKey, item.getText(), status);
            } else {
                Long bizId = item.getBizId();
                if (bizType == 1 || bizType == 2) {
                    bizId = version.getSurveyId();
                } else if (bizType == 7 || bizType == 8) {
                    bizId = versionId;
                } else if (bizType == 6) {
                    if (bizId == null) {
                        bizId = 0L;
                    }
                    SurveyVersionQuestion relation = relationMapper.selectById(bizId);
                    if (bizId != 0L && (relation == null || !versionId.equals(relation.getVersionId()))) {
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
        SurveyVersion version = requireEditableVersion(versionId);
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
        completenessChecker.validate(versionId, langs);
        version.setDefaultLang(defaultLang);
        version.setSupportLangs(new ArrayList<>(langs));
        SurveyAuditHelper.fillUpdate(version);
        versionMapper.updateById(version);
    }

    /**
     * 预检题目译文完整性（langs 为空时取版本语言集合），返回缺失明细
     */
    @Override
    public List<MissingTranslationDto> validate(Long versionId, List<Integer> langs) {
        SurveyVersion version = requireVersion(versionId);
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
        List<SurveyVersionQuestion> relations = relationMapper.selectList(
            Wrappers.<SurveyVersionQuestion>lambdaQuery()
                .eq(SurveyVersionQuestion::getVersionId, versionId)
                .eq(SurveyVersionQuestion::getEnable, QuestionEnableEnum.ENABLED.getCode())
                .orderByAsc(SurveyVersionQuestion::getQuestionNo));
        if (relations.isEmpty() || targetLangs.isEmpty()) {
            return List.of();
        }
        Set<Long> questionIds = new HashSet<>();
        relations.forEach(r -> questionIds.add(r.getQuestionId()));
        Map<Long, Question> questionMap = new HashMap<>();
        questionMapper.selectBatchIds(questionIds).forEach(q -> questionMap.put(q.getId(), q));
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
        for (SurveyVersionQuestion relation : relations) {
            Question question = questionMap.get(relation.getQuestionId());
            if (question == null) {
                continue;
            }
            int sourceLang = question.getLang() == null ? 0 : question.getLang();
            for (Integer lang : targetLangs) {
                if (lang == sourceLang) {
                    continue;
                }
                Set<String> keys = valid.getOrDefault(question.getId(), Set.of());
                addMissing(missing, keys, relation, question, lang, "question_title", "", question.getQuestionTitle());
                if (StringUtils.isNotBlank(question.getQuestionText())) {
                    addMissing(missing, keys, relation, question, lang, "question_text", "", question.getQuestionTitle());
                }
                if (StringUtils.isNotBlank(question.getFillHint())) {
                    addMissing(missing, keys, relation, question, lang, "fill_hint", "", question.getQuestionTitle());
                }
                if (StringUtils.isNotBlank(question.getOptions())) {
                    JsonNode options = JsonSupport.parse(question.getOptions());
                    if (options != null && options.isArray()) {
                        for (JsonNode option : options) {
                            if (option != null && option.has("key")) {
                                String key = option.get("key").asText();
                                addMissing(missing, keys, relation, question, lang, "label", key, question.getQuestionTitle());
                            }
                        }
                    }
                }
                for (String schemaKey : QuestionSchemaLabelSupport.schemaLabelKeys(question)) {
                    addMissing(missing, keys, relation, question, lang, "schema_label", schemaKey, question.getQuestionTitle());
                }
            }
        }
        return missing;
    }

    /**
     * 记录一条缺失译文明细
     */
    private void addMissing(List<MissingTranslationDto> missing, Set<String> keys, SurveyVersionQuestion relation,
                            Question question, Integer lang, String field, String optionKey, String title) {
        if (!keys.contains(lang + "|" + field + "|" + optionKey)) {
            missing.add(new MissingTranslationDto(question.getId(), relation.getQuestionNo(), title, field, optionKey, lang));
        }
    }

    /**
     * 题目译文定位键与语言校验（§3.5.3 / §5.1.4）
     */
    private void validateQuestionTextKey(Question question, Integer lang, String field, String optionKey) {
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
            Set<String> allowed = QuestionSchemaLabelSupport.schemaLabelKeys(question);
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
    private void upsertQuestionTextWithCow(Long versionId, SurveyVersionQuestion relation, Integer lang,
                                           String field, String optionKey, String text, int status) {
        Long questionId = relation.getQuestionId();
        List<QuestionText> rows = cowSupport.listTexts(questionId);
        QuestionText target = findText(rows, lang, field, optionKey);
        boolean modifyingEffective = target != null && isEffective(target)
            && (!Objects.equals(text, target.getText()) || status != target.getTranslateStatus());
        if (modifyingEffective && cowSupport.countReferences(questionId) >= 1) {
            Long newQuestionId = cowSupport.forkQuestion(questionId);
            cowSupport.rebindVersionQuestions(versionId, questionId, newQuestionId);
            cowSupport.deleteUnreferencedQuestions(List.of(questionId));
            relation.setQuestionId(newQuestionId);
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
    private void upsertSurveyText(SurveyVersion version, int bizType, Long bizId, String optionKey,
                                  String field, Integer lang, String text, int status) {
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
     * 获取问卷版本，不存在或已删除时抛出异常
     */
    private SurveyVersion requireVersion(Long versionId) {
        SurveyVersion version = versionMapper.selectById(versionId);
        if (version == null || VersionStatusEnum.DELETED.getCode().equals(version.getStatus())) {
            throw new ServiceException("问卷版本不存在");
        }
        return version;
    }

    /**
     * 获取可编辑的问卷版本（仅草稿或已驳回）
     */
    private SurveyVersion requireEditableVersion(Long versionId) {
        SurveyVersion version = requireVersion(versionId);
        if (!VersionStatusEnum.DRAFT.getCode().equals(version.getStatus())
            && !VersionStatusEnum.REJECTED.getCode().equals(version.getStatus())) {
            throw new ServiceException("仅草稿或已驳回版本可编辑");
        }
        return version;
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
}
