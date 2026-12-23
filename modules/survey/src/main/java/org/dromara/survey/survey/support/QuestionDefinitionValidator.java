package org.dromara.survey.survey.support;

import com.fasterxml.jackson.databind.JsonNode;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.survey.engine.question.QuestionPayload;
import org.dromara.survey.engine.question.QuestionType;
import org.dromara.survey.engine.question.QuestionValidator;
import org.dromara.survey.support.utils.JsonSupport;
import org.dromara.survey.survey.domain.dto.QuestionSaveDto;
import org.dromara.survey.survey.domain.enums.SurveyLangEnum;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

/**
 * 题目库内容定义校验（保存题目时在问卷域执行）
 * <p>
 * 域级字段（标题/提示/语言/归属范围/评分模式）与落库归一化（默认值、清空不适用字段、评分 min/max 派生）
 * 在问卷域处理；各题型 options / options_schema 契约统一委托题目引擎
 * {@link QuestionValidator#validateDefinition}（单一校验源，见《问卷题目架构设计》§5.1.4 A 部分）。
 * </p>
 */
@Component
public class QuestionDefinitionValidator {

    private final QuestionValidator questionValidator;

    /**
     * 构造题目定义校验器
     */
    public QuestionDefinitionValidator(QuestionValidator questionValidator) {
        this.questionValidator = questionValidator;
    }

    /**
     * 校验并归一化题目库内容字段（默认值、评分 min/max、文本长度、归属科室）
     */
    public void validateAndNormalize(QuestionSaveDto dto) {
        if (dto.getQuestionType() == null) {
            throw new ServiceException("题型不能为空");
        }
        QuestionType type = QuestionType.of(dto.getQuestionType());
        if (StringUtils.isBlank(dto.getQuestionTitle())) {
            throw new ServiceException("题目标题不能为空");
        }
        if (dto.getQuestionTitle().length() > 500) {
            throw new ServiceException("题目标题长度不能超过500个字符");
        }
        if (dto.getFillHint() != null && dto.getFillHint().length() > 500) {
            throw new ServiceException("填写提示长度不能超过500个字符");
        }
        if (dto.getLang() == null) {
            dto.setLang(SurveyLangEnum.ZH_CN.getCode());
        }
        SurveyLangEnum.of(dto.getLang());

        // 归属范围
        if (dto.getBelongScope() == null) {
            dto.setBelongScope(1);
        }
        if (dto.getBelongScope() != 1 && dto.getBelongScope() != 2) {
            throw new ServiceException("题目可见范围非法");
        }
        if (dto.getBelongScope() == 2) {
            if (dto.getDeptId() == null) {
                throw new ServiceException("本科室私有题目必须指定归属科室");
            }
        } else {
            dto.setDeptId(null);
            dto.setDeptName(null);
        }
        // 关联科室可选；非空时由 Service 层经机构服务校验科室存在
        if (dto.getRelatedDeptId() != null && dto.getRelatedDeptId() <= 0) {
            throw new ServiceException("关联科室ID非法");
        }

        // 评分量表模式仅题型2有效
        if (type != QuestionType.RATING) {
            dto.setRatingMode(0);
        } else if (dto.getRatingMode() == null) {
            dto.setRatingMode(0);
        }

        // 题型契约统一委托引擎 handler；评分 min/max 由问卷域派生，不透传入参
        boolean rating = type == QuestionType.RATING;
        questionValidator.validateDefinition(new QuestionPayload(
            type.getCode(),
            JsonSupport.toJson(dto.getOptions()),
            JsonSupport.toJson(dto.getOptionsSchema()),
            rating ? null : dto.getMinValue(),
            rating ? null : dto.getMaxValue(),
            dto.getTextMaxLength(),
            Integer.valueOf(1).equals(dto.getRequired()),
            dto.getRatingMode()));

        normalize(dto, type);
    }

    /**
     * 归一化写回：清空题型不适用的字段、补默认值、派生评分 min/max
     */
    private static void normalize(QuestionSaveDto dto, QuestionType type) {
        switch (type) {
            case SINGLE_CHOICE, MULTI_CHOICE, DROPDOWN -> {
                dto.setOptionsSchema(null);
                dto.setMinValue(null);
                dto.setMaxValue(null);
            }
            case LONG_TEXT -> normalizeText(dto, 2000);
            case SHORT_TEXT -> normalizeText(dto, 200);
            case RATING -> normalizeRating(dto);
            case MULTI_BLANK, MATRIX, CASCADE, FILE -> {
                dto.setOptions(null);
                dto.setMinValue(null);
                dto.setMaxValue(null);
            }
            case RANKING -> {
                dto.setMinValue(null);
                dto.setMaxValue(null);
            }
        }
    }

    /**
     * 归一化文本/多空等文本类题型的定义字段
     */
    private static void normalizeText(QuestionSaveDto dto, int defaultMaxLength) {
        dto.setOptions(null);
        dto.setOptionsSchema(null);
        if (dto.getTextMaxLength() == null) {
            dto.setTextMaxLength(defaultMaxLength);
        }
        dto.setMinValue(null);
        dto.setMaxValue(null);
    }

    /**
     * 归一化评分题定义（数值量表与选项量表两类）
     */
    private static void normalizeRating(QuestionSaveDto dto) {
        int ratingMode = dto.getRatingMode() == null ? 0 : dto.getRatingMode();
        if (ratingMode == 0) {
            dto.setOptions(null);
            JsonNode schema = dto.getOptionsSchema();
            dto.setMinValue(schema.get("min").decimalValue());
            dto.setMaxValue(schema.get("max").decimalValue());
            return;
        }
        dto.setOptionsSchema(null);
        BigDecimal min = null;
        BigDecimal max = null;
        for (JsonNode opt : dto.getOptions()) {
            BigDecimal score = opt.get("score").decimalValue();
            min = min == null || score.compareTo(min) < 0 ? score : min;
            max = max == null || score.compareTo(max) > 0 ? score : max;
        }
        dto.setMinValue(min);
        dto.setMaxValue(max);
    }

    /**
     * 提取选项 JSON 中的 key 集合
     */
    public static Set<String> optionKeys(JsonNode options) {
        Set<String> keys = new HashSet<>();
        if (options != null && options.isArray()) {
            for (JsonNode opt : options) {
                if (opt != null && opt.isObject()) {
                    JsonNode key = opt.get("key");
                    if (key != null && !key.isNull() && StringUtils.isNotBlank(key.asText())) {
                        keys.add(key.asText());
                    }
                }
            }
        }
        return keys;
    }

    /**
     * 校验选项 key 是否全部存在（用于逻辑规则保存校验）
     */
    public static boolean containsAllOptionKeys(JsonNode options, Iterable<String> keys) {
        Set<String> all = optionKeys(options);
        Iterator<String> it = keys.iterator();
        while (it.hasNext()) {
            if (!all.contains(it.next())) {
                return false;
            }
        }
        return true;
    }
}
