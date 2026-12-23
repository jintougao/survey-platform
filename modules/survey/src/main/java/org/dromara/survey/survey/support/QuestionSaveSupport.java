package org.dromara.survey.survey.support;

import com.fasterxml.jackson.databind.JsonNode;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.survey.support.utils.JsonSupport;
import org.dromara.survey.survey.domain.Question;
import org.dromara.survey.survey.domain.dto.QuestionSaveDto;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * 题目库内容字段读写与差异判定（问卷题目 / 模板题目共用）
 */
public final class QuestionSaveSupport {

    /**
     * 私有构造，工具类禁止实例化
     */
    private QuestionSaveSupport() {
    }

    /**
     * 将入参 DTO 的题目内容字段写入题目实体
     */
    public static void applyContent(Question question, QuestionSaveDto dto) {
        question.setQuestionType(dto.getQuestionType());
        question.setRatingMode(dto.getRatingMode() == null ? 0 : dto.getRatingMode());
        question.setLang(dto.getLang());
        question.setQuestionTitle(dto.getQuestionTitle());
        question.setQuestionText(dto.getQuestionText());
        question.setFillHint(dto.getFillHint());
        question.setOptions(JsonSupport.toJson(dto.getOptions()));
        question.setOptionsSchema(JsonSupport.toJson(dto.getOptionsSchema()));
        question.setTextMaxLength(dto.getTextMaxLength());
        question.setMinValue(dto.getMinValue());
        question.setMaxValue(dto.getMaxValue());
        question.setBelongScope(dto.getBelongScope());
        question.setDeptId(dto.getDeptId());
        question.setDeptName(dto.getDeptName());
        question.setRelatedDeptId(dto.getRelatedDeptId());
    }

    /**
     * 判断入参 DTO 是否携带任一题目内容字段
     */
    public static boolean hasContentField(QuestionSaveDto dto) {
        return dto.getQuestionType() != null || dto.getQuestionTitle() != null || dto.getQuestionText() != null
            || dto.getFillHint() != null || dto.getOptions() != null || dto.getOptionsSchema() != null
            || dto.getRatingMode() != null || dto.getLang() != null || dto.getTextMaxLength() != null
            || dto.getMinValue() != null || dto.getMaxValue() != null
            || dto.getBelongScope() != null || dto.getDeptId() != null || dto.getDeptName() != null
            || dto.getRelatedDeptId() != null;
    }

    /**
     * 合并已有题目与入参 DTO，得到用于校验与差异判断的候选内容
     */
    public static QuestionSaveDto buildCandidate(Question existing, QuestionSaveDto dto) {
        QuestionSaveDto candidate = new QuestionSaveDto();
        candidate.setQuestionType(dto.getQuestionType() != null ? dto.getQuestionType() : existing.getQuestionType());
        candidate.setRatingMode(dto.getRatingMode() != null ? dto.getRatingMode() : existing.getRatingMode());
        candidate.setLang(dto.getLang() != null ? dto.getLang() : existing.getLang());
        candidate.setQuestionTitle(dto.getQuestionTitle() != null ? dto.getQuestionTitle() : existing.getQuestionTitle());
        candidate.setQuestionText(dto.getQuestionText() != null ? dto.getQuestionText() : existing.getQuestionText());
        candidate.setFillHint(dto.getFillHint() != null ? dto.getFillHint() : existing.getFillHint());
        candidate.setOptions(dto.getOptions() != null ? dto.getOptions() : parseJson(existing.getOptions()));
        candidate.setOptionsSchema(dto.getOptionsSchema() != null ? dto.getOptionsSchema() : parseJson(existing.getOptionsSchema()));
        candidate.setTextMaxLength(dto.getTextMaxLength() != null ? dto.getTextMaxLength() : existing.getTextMaxLength());
        candidate.setMinValue(dto.getMinValue() != null ? dto.getMinValue() : existing.getMinValue());
        candidate.setMaxValue(dto.getMaxValue() != null ? dto.getMaxValue() : existing.getMaxValue());
        candidate.setBelongScope(dto.getBelongScope() != null ? dto.getBelongScope() : existing.getBelongScope());
        candidate.setDeptId(dto.getDeptId() != null ? dto.getDeptId()
            : (dto.getBelongScope() != null ? null : existing.getDeptId()));
        candidate.setDeptName(dto.getDeptName() != null ? dto.getDeptName()
            : (dto.getBelongScope() != null ? null : existing.getDeptName()));
        candidate.setRelatedDeptId(dto.getRelatedDeptId() != null ? dto.getRelatedDeptId() : existing.getRelatedDeptId());
        return candidate;
    }

    /**
     * 比较已有题目与候选内容是否存在实质差异
     */
    public static boolean isContentChanged(Question existing, QuestionSaveDto candidate) {
        return !Objects.equals(existing.getQuestionType(), candidate.getQuestionType())
            || !Objects.equals(nvl(existing.getRatingMode()), nvl(candidate.getRatingMode()))
            || !Objects.equals(nvl(existing.getLang()), nvl(candidate.getLang()))
            || !Objects.equals(existing.getQuestionTitle(), candidate.getQuestionTitle())
            || !Objects.equals(existing.getQuestionText(), candidate.getQuestionText())
            || !Objects.equals(existing.getFillHint(), candidate.getFillHint())
            || !JsonSupport.jsonEquals(candidate.getOptions(), existing.getOptions())
            || !JsonSupport.jsonEquals(candidate.getOptionsSchema(), existing.getOptionsSchema())
            || !Objects.equals(existing.getTextMaxLength(), candidate.getTextMaxLength())
            || !decimalEquals(existing.getMinValue(), candidate.getMinValue())
            || !decimalEquals(existing.getMaxValue(), candidate.getMaxValue())
            || !Objects.equals(nvl(existing.getBelongScope()), nvl(candidate.getBelongScope()))
            || !Objects.equals(existing.getDeptId(), candidate.getDeptId())
            || !Objects.equals(existing.getDeptName(), candidate.getDeptName())
            || !Objects.equals(existing.getRelatedDeptId(), candidate.getRelatedDeptId());
    }

    /**
     * 校验二值开关字段只能为 0 或 1
     */
    public static void validateBinaryFlag(Integer value, String message) {
        if (!Integer.valueOf(0).equals(value) && !Integer.valueOf(1).equals(value)) {
            throw new ServiceException(message);
        }
    }

    /**
     * 去除字符串首尾空白，空串归一化为 null
     */
    public static String trimToNull(String value) {
        return StringUtils.isBlank(value) ? null : value.trim();
    }

    /**
     * 解析 JSON 字符串，空串返回 null
     */
    private static JsonNode parseJson(String json) {
        return StringUtils.isBlank(json) ? null : JsonSupport.parse(json);
    }

    /**
     * 将 null 的整数归一化为 0
     */
    private static Integer nvl(Integer value) {
        return value == null ? 0 : value;
    }

    /**
     * 比较两个 BigDecimal 数值是否相等（忽略精度差异）
     */
    private static boolean decimalEquals(BigDecimal a, BigDecimal b) {
        if (a == null || b == null) {
            return a == null && b == null;
        }
        return a.compareTo(b) == 0;
    }
}
