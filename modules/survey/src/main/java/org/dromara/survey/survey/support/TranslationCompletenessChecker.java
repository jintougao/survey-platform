package org.dromara.survey.survey.support;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.dromara.survey.support.utils.JsonSupport;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.survey.survey.domain.Question;
import org.dromara.survey.survey.domain.QuestionText;
import org.dromara.survey.survey.domain.SurveyVersionQuestion;
import org.dromara.survey.survey.domain.enums.QuestionEnableEnum;
import org.dromara.survey.survey.domain.enums.SurveyLangEnum;
import org.dromara.survey.survey.mapper.QuestionMapper;
import org.dromara.survey.survey.mapper.QuestionTextMapper;
import org.dromara.survey.survey.mapper.SurveyVersionQuestionMapper;
import org.dromara.survey.survey.support.QuestionSchemaLabelSupport;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 题目译文完整性校验（《问卷题目架构设计》§3.5.3 / §5.12）
 * <p>
 * 创建/切换/新增问卷语言时，版本内全部启用题目须在题目库具备所选语言完整译文
 * （{@code question_text} 中 translate_status=2 且 text 非空）。
 * </p>
 */
@Component
@RequiredArgsConstructor
public class TranslationCompletenessChecker {

    private static final int TRANSLATE_CONFIRMED = 2;

    private final SurveyVersionQuestionMapper versionQuestionMapper;
    private final QuestionMapper questionMapper;
    private final QuestionTextMapper questionTextMapper;

    /**
     * 校验版本题目译文是否完整；缺失则抛出业务异常并携带缺失明细
     *
     * @param versionId 版本ID
     * @param langs     目标语言集合（supportLangs ∪ {defaultLang}）
     */
    public void validate(Long versionId, Collection<Integer> langs) {
        Set<Integer> targetLangs = new LinkedHashSet<>(langs);
        if (targetLangs.isEmpty()) {
            return;
        }
        targetLangs.forEach(SurveyLangEnum::of);

        List<SurveyVersionQuestion> relations = versionQuestionMapper.selectList(
            Wrappers.<SurveyVersionQuestion>lambdaQuery()
                .eq(SurveyVersionQuestion::getVersionId, versionId)
                .eq(SurveyVersionQuestion::getEnable, QuestionEnableEnum.ENABLED.getCode())
                .orderByAsc(SurveyVersionQuestion::getQuestionNo));
        if (relations.isEmpty()) {
            return;
        }
        Set<Long> questionIds = new HashSet<>();
        relations.forEach(r -> questionIds.add(r.getQuestionId()));
        Map<Long, Question> questionMap = new HashMap<>();
        questionMapper.selectBatchIds(questionIds).forEach(q -> questionMap.put(q.getId(), q));

        List<QuestionText> texts = questionTextMapper.selectList(
            Wrappers.<QuestionText>lambdaQuery().in(QuestionText::getQuestionId, questionIds));
        Set<String> validKeys = new HashSet<>();
        for (QuestionText text : texts) {
            if (text.getTranslateStatus() != null && text.getTranslateStatus() == TRANSLATE_CONFIRMED
                && StringUtils.isNotBlank(text.getText())) {
                validKeys.add(key(text.getQuestionId(), text.getLang(), text.getField(),
                    text.getOptionKey() == null ? "" : text.getOptionKey()));
            }
        }

        List<String> missing = new ArrayList<>();
        for (SurveyVersionQuestion relation : relations) {
            Question question = questionMap.get(relation.getQuestionId());
            if (question == null) {
                continue;
            }
            int sourceLang = question.getLang() == null ? SurveyLangEnum.ZH_CN.getCode() : question.getLang();
            for (Integer lang : targetLangs) {
                if (lang == sourceLang) {
                    continue;
                }
                checkRequired(missing, relation, question, lang, validKeys);
            }
        }
        if (!missing.isEmpty()) {
            String detail = String.join("；", missing.subList(0, Math.min(10, missing.size())));
            if (missing.size() > 10) {
                detail += "...（共" + missing.size() + "项）";
            }
            throw new ServiceException("题目缺少所选语言译文，请先补全：" + detail);
        }
    }

    /**
     * 校验单道题目在目标语言下的必填译文是否齐全
     */
    private void checkRequired(List<String> missing, SurveyVersionQuestion relation, Question question,
                               Integer lang, Set<String> validKeys) {
        Long qid = question.getId();
        String prefix = "第" + relation.getQuestionNo() + "题[" + question.getQuestionTitle() + "]";
        checkField(missing, validKeys, qid, lang, "question_title", "", prefix + "标题");
        if (StringUtils.isNotBlank(question.getQuestionText())) {
            checkField(missing, validKeys, qid, lang, "question_text", "", prefix + "题干");
        }
        if (StringUtils.isNotBlank(question.getFillHint())) {
            checkField(missing, validKeys, qid, lang, "fill_hint", "", prefix + "填写提示");
        }
        if (StringUtils.isNotBlank(question.getOptions())) {
            try {
                JsonNode options = JsonSupport.parse(question.getOptions());
                if (options != null && options.isArray()) {
                    for (JsonNode option : options) {
                        if (option != null && option.has("key") && !option.get("key").isNull()) {
                            String key = option.get("key").asText();
                            checkField(missing, validKeys, qid, lang, "label", key,
                                prefix + "选项[" + key + "]");
                        }
                    }
                }
            } catch (Exception ignored) {
                // 存量脏数据不影响语言配置校验主流程
            }
        }
        for (String schemaKey : QuestionSchemaLabelSupport.schemaLabelKeys(question)) {
            checkField(missing, validKeys, qid, lang, "schema_label", schemaKey, prefix + "题型文案[" + schemaKey + "]");
        }
    }

    /**
     * 校验单个译文字段是否存在，缺失时记录明细
     */
    private void checkField(List<String> missing, Set<String> validKeys, Long questionId, Integer lang,
                            String field, String optionKey, String desc) {
        if (!validKeys.contains(key(questionId, lang, field, optionKey))) {
            missing.add(desc + "(lang=" + lang + ")");
        }
    }

    /**
     * 构造题目译文存在性校验键
     */
    private String key(Long questionId, Integer lang, String field, String optionKey) {
        return questionId + "|" + lang + "|" + field + "|" + (optionKey == null ? "" : optionKey);
    }
}
