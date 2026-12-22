package org.dromara.survey.survey.support;

import com.fasterxml.jackson.databind.JsonNode;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.survey.engine.question.QuestionType;
import org.dromara.survey.survey.domain.enums.SurveyLangEnum;
import org.dromara.survey.survey.service.dto.QuestionSaveDto;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 题目库内容定义校验（保存题目时在问卷域执行的结构校验）
 * <p>
 * 对应《问卷题目架构设计》§5.1.4 A 部分；各题型 options / options_schema 契约与
 * question-engine 中各题型 handler 的 {@code validateDefinition} 保持同源，
 * 避免保存期放行、作答期被 handler 拒绝的不一致问题。
 * </p>
 */
public final class QuestionDefinitionValidator {

    /** 选项/矩阵/级联 key 合法格式（与 EngineJson.isValidKey 保持一致） */
    private static final String OPTION_KEY_REGEX = "[A-Za-z0-9_\\-]{1,32}";
    /** 矩阵行/列 key 合法格式（与 MatrixHandler.axes 保持一致） */
    private static final String MATRIX_KEY_REGEX = "[A-Za-z0-9_]{1,32}";
    /** 选择题与矩阵行/列数量上限 */
    private static final int MAX_OPTION_SIZE = 50;
    /** 级联题节点数量上限 */
    private static final int MAX_CASCADE_OPTIONS = 2000;
    /** 文件上传题系统扩展名白名单（与 FileUploadHandler 保持一致） */
    private static final Set<String> FILE_ALLOWED_EXT = Set.of(
        "jpg", "jpeg", "png", "gif", "pdf", "doc", "docx", "xls", "xlsx");
    /** 多空填空允许的子项输入类型 */
    private static final Set<String> MULTI_BLANK_TYPES = Set.of("text", "number", "phone", "email");

    private QuestionDefinitionValidator() {
    }

    /**
     * 校验并归一化题目库内容字段（默认值、评分 min/max、文本长度、归属科室）
     */
    public static void validateAndNormalize(QuestionSaveDto dto) {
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

        switch (type) {
            case SINGLE_CHOICE, MULTI_CHOICE, DROPDOWN -> validateChoiceOptions(dto);
            case RATING -> validateRating(dto);
            case LONG_TEXT -> validateText(dto, 2000);
            case SHORT_TEXT -> validateText(dto, 200);
            case MULTI_BLANK -> validateMultiBlank(dto);
            case MATRIX -> validateMatrix(dto);
            case CASCADE -> validateCascade(dto);
            case RANKING -> validateRanking(dto);
            case FILE -> validateFile(dto);
            default -> throw new ServiceException("不支持的题型: " + type.getCode());
        }
    }

    private static void validateChoiceOptions(QuestionSaveDto dto) {
        requireOptions(dto, 2);
        if (dto.getOptions().size() > MAX_OPTION_SIZE) {
            throw new ServiceException("选项数量不能超过" + MAX_OPTION_SIZE + "项");
        }
        if (dto.getOptionsSchema() != null && !dto.getOptionsSchema().isNull()) {
            throw new ServiceException("选择题不支持 optionsSchema");
        }
        dto.setOptionsSchema(null);
        if (dto.getTextMaxLength() != null) {
            throw new ServiceException("选择题不支持 textMaxLength");
        }
        dto.setMinValue(null);
        dto.setMaxValue(null);
    }

    private static void validateText(QuestionSaveDto dto, int defaultMaxLength) {
        if (dto.getOptions() != null && !dto.getOptions().isNull()) {
            throw new ServiceException("文本题不支持选项");
        }
        if (dto.getOptionsSchema() != null && !dto.getOptionsSchema().isNull()) {
            throw new ServiceException("文本题不支持 optionsSchema");
        }
        dto.setOptions(null);
        dto.setOptionsSchema(null);
        int maxLength = dto.getTextMaxLength() == null ? defaultMaxLength : dto.getTextMaxLength();
        if (maxLength < 1 || maxLength > 2000) {
            throw new ServiceException("文本最大长度须在1~2000之间");
        }
        dto.setTextMaxLength(maxLength);
        dto.setMinValue(null);
        dto.setMaxValue(null);
    }

    private static void validateRating(QuestionSaveDto dto) {
        int ratingMode = dto.getRatingMode() == null ? 0 : dto.getRatingMode();
        if (ratingMode != 0 && ratingMode != 1) {
            throw new ServiceException("评分量表模式非法");
        }
        dto.setRatingMode(ratingMode);
        if (dto.getTextMaxLength() != null) {
            throw new ServiceException("评分题不支持 textMaxLength");
        }
        if (ratingMode == 0) {
            if (dto.getOptions() != null && !dto.getOptions().isNull()
                && !(dto.getOptions().isArray() && dto.getOptions().isEmpty())) {
                throw new ServiceException("评分题数值量表不使用选项");
            }
            dto.setOptions(null);
            JsonNode schema = dto.getOptionsSchema();
            if (schema == null || !schema.isObject()) {
                throw new ServiceException("评分题数值量表必须配置 optionsSchema");
            }
            BigDecimal min = decimalField(schema, "min", "评分题最小值非法");
            BigDecimal max = decimalField(schema, "max", "评分题最大值非法");
            if (min.compareTo(max) >= 0) {
                throw new ServiceException("评分题最小值必须小于最大值");
            }
            if (schema.has("step") && !schema.get("step").isNull()) {
                BigDecimal step = decimalField(schema, "step", "评分步长非法");
                BigDecimal range = max.subtract(min);
                if (step.compareTo(new BigDecimal("0.01")) < 0 || step.compareTo(range) > 0) {
                    throw new ServiceException("评分步长非法");
                }
            }
            dto.setMinValue(min);
            dto.setMaxValue(max);
        } else {
            JsonNode options = dto.getOptions();
            if (options == null || !options.isArray() || options.size() < 2) {
                throw new ServiceException("评分题选项量表至少需要2个选项");
            }
            if (dto.getOptionsSchema() != null && !dto.getOptionsSchema().isNull()) {
                throw new ServiceException("评分题选项量表不支持 optionsSchema");
            }
            dto.setOptionsSchema(null);
            Set<String> keys = new HashSet<>();
            BigDecimal min = null;
            BigDecimal max = null;
            for (JsonNode opt : options) {
                if (opt == null || !opt.isObject()) {
                    throw new ServiceException("评分选项格式非法");
                }
                String key = text(opt, "key");
                if (StringUtils.isBlank(key)) {
                    throw new ServiceException("评分选项key不能为空");
                }
                key = key.trim();
                if (!key.matches(OPTION_KEY_REGEX)) {
                    throw new ServiceException("评分选项key非法: " + key);
                }
                if (!keys.add(key)) {
                    throw new ServiceException("评分选项key重复: " + key);
                }
                if (StringUtils.isBlank(text(opt, "label"))) {
                    throw new ServiceException("评分选项文案不能为空");
                }
                if (!opt.has("score") || opt.get("score").isNull() || !opt.get("score").isNumber()) {
                    throw new ServiceException("评分选项分值无效");
                }
                BigDecimal score = opt.get("score").decimalValue();
                min = (min == null || score.compareTo(min) < 0) ? score : min;
                max = (max == null || score.compareTo(max) > 0) ? score : max;
            }
            dto.setMinValue(min);
            dto.setMaxValue(max);
        }
    }

    private static void validateMultiBlank(QuestionSaveDto dto) {
        if (dto.getOptions() != null && !dto.getOptions().isNull()) {
            throw new ServiceException("多空填空题不支持选项");
        }
        dto.setOptions(null);
        // 多空填空各子项自带 maxLength，题目级 text_max_length 必须为空（§5.1.2）
        if (dto.getTextMaxLength() != null) {
            throw new ServiceException("多空填空题不支持 textMaxLength");
        }
        JsonNode schema = dto.getOptionsSchema();
        if (schema == null || !schema.isArray() || schema.isEmpty()) {
            throw new ServiceException("多空填空题必须配置 optionsSchema");
        }
        Set<String> subKeys = new HashSet<>();
        for (JsonNode item : schema) {
            if (item == null || !item.isObject()) {
                throw new ServiceException("多空填空 schema 格式非法");
            }
            String subKey = text(item, "subKey");
            if (StringUtils.isBlank(subKey) || !subKeys.add(subKey.trim())) {
                throw new ServiceException("多空填空 subKey 不能为空且不能重复");
            }
            // type 缺省按 text 处理（与 MultiBlankHandler 保持一致）
            String type = text(item, "type");
            if (StringUtils.isBlank(type)) {
                type = "text";
            }
            if (!MULTI_BLANK_TYPES.contains(type)) {
                throw new ServiceException("多空填空子项类型非法: " + type);
            }
            int maxLength = 200;
            if (item.has("maxLength") && !item.get("maxLength").isNull()) {
                if (!item.get("maxLength").isNumber()) {
                    throw new ServiceException("多空填空子项 maxLength 非法");
                }
                maxLength = item.get("maxLength").asInt();
            }
            if (maxLength < 1 || maxLength > 2000) {
                throw new ServiceException("多空填空子项 maxLength 须在1~2000之间");
            }
        }
        dto.setMinValue(null);
        dto.setMaxValue(null);
    }

    private static void validateMatrix(QuestionSaveDto dto) {
        if (dto.getOptions() != null && !dto.getOptions().isNull()) {
            throw new ServiceException("矩阵题不支持 options");
        }
        dto.setOptions(null);
        JsonNode schema = dto.getOptionsSchema();
        if (schema == null || !schema.isObject()) {
            throw new ServiceException("矩阵题必须配置 optionsSchema");
        }
        // mode 缺省为 single（与 MatrixHandler 保持一致）
        String mode = text(schema, "mode");
        if (StringUtils.isBlank(mode)) {
            mode = "single";
        }
        if (!"single".equals(mode) && !"multi".equals(mode)) {
            throw new ServiceException("矩阵题模式非法");
        }
        validateKeyedArray(schema.get("rows"), "矩阵行", true);
        validateKeyedArray(schema.get("cols"), "矩阵列", true);
        if (schema.get("cols").size() < 2) {
            throw new ServiceException("矩阵题至少需要2列");
        }
        dto.setMinValue(null);
        dto.setMaxValue(null);
    }

    private static void validateCascade(QuestionSaveDto dto) {
        if (dto.getOptions() != null && !dto.getOptions().isNull()) {
            throw new ServiceException("级联题不支持 options");
        }
        dto.setOptions(null);
        JsonNode schema = dto.getOptionsSchema();
        if (schema == null || !schema.isObject()) {
            throw new ServiceException("级联题必须配置 optionsSchema");
        }
        JsonNode levels = schema.get("levels");
        if (levels == null || !levels.isArray() || levels.isEmpty() || levels.size() > 5) {
            throw new ServiceException("级联题层级数量须在1~5之间");
        }
        // 层级 key → 层级下标（从 0 开始）
        Map<String, Integer> levelIndex = new HashMap<>();
        for (JsonNode level : levels) {
            if (level == null || !level.isObject()) {
                throw new ServiceException("级联题层级格式非法");
            }
            String key = text(level, "key");
            if (StringUtils.isBlank(key)) {
                throw new ServiceException("级联题层级key不能为空");
            }
            if (StringUtils.isBlank(text(level, "label"))) {
                throw new ServiceException("级联题层级文案不能为空");
            }
            if (levelIndex.put(key, levelIndex.size()) != null) {
                throw new ServiceException("级联题层级key重复: " + key);
            }
        }
        JsonNode options = schema.get("options");
        if (options == null || !options.isArray() || options.isEmpty()) {
            throw new ServiceException("级联题 options 不能为空");
        }
        if (options.size() > MAX_CASCADE_OPTIONS) {
            throw new ServiceException("级联题选项数量不能超过" + MAX_CASCADE_OPTIONS);
        }
        // minDepth 缺省 1（与 CascadeHandler 保持一致）
        int minDepth = 1;
        if (schema.has("minDepth") && !schema.get("minDepth").isNull()) {
            if (!schema.get("minDepth").isNumber()) {
                throw new ServiceException("级联题 minDepth 非法");
            }
            minDepth = schema.get("minDepth").asInt();
        }
        if (minDepth < 1 || minDepth > levels.size()) {
            throw new ServiceException("级联题 minDepth 非法");
        }
        if (schema.has("requireFullPath") && !schema.get("requireFullPath").isNull()
            && !schema.get("requireFullPath").isBoolean()) {
            throw new ServiceException("级联题 requireFullPath 非法");
        }
        // 第一遍：校验选项自身字段并建立 key → 选项/层级索引，允许父子声明顺序任意
        Map<String, String> optionLevel = new HashMap<>();
        for (JsonNode opt : options) {
            if (opt == null || !opt.isObject()) {
                throw new ServiceException("级联题选项格式非法");
            }
            String key = text(opt, "key");
            if (StringUtils.isBlank(key)) {
                throw new ServiceException("级联题选项 key 不能为空");
            }
            if (optionLevel.containsKey(key)) {
                throw new ServiceException("级联题选项 key 重复: " + key);
            }
            if (StringUtils.isBlank(text(opt, "label"))) {
                throw new ServiceException("级联题选项文案不能为空");
            }
            String level = text(opt, "level");
            if (StringUtils.isBlank(level)) {
                throw new ServiceException("级联题选项 level 不能为空");
            }
            if (!levelIndex.containsKey(level)) {
                throw new ServiceException("级联题选项层级不存在: " + level);
            }
            optionLevel.put(key, level);
        }
        // 第二遍：非首级选项必须声明 parent，且 parent 属于上一级（避免顺序依赖误判）
        for (JsonNode opt : options) {
            String key = text(opt, "key");
            int idx = levelIndex.get(optionLevel.get(key));
            if (idx == 0) {
                continue;
            }
            String parent = text(opt, "parent");
            if (StringUtils.isBlank(parent)) {
                throw new ServiceException("级联题非首级选项必须指定父级");
            }
            Integer parentLevel = optionLevel.containsKey(parent) ? levelIndex.get(optionLevel.get(parent)) : null;
            if (parentLevel == null || parentLevel != idx - 1) {
                throw new ServiceException("级联题父级选项非法: " + parent);
            }
        }
        dto.setMinValue(null);
        dto.setMaxValue(null);
    }

    private static void validateRanking(QuestionSaveDto dto) {
        requireOptions(dto, 2);
        JsonNode schema = dto.getOptionsSchema();
        if (schema != null && !schema.isNull()) {
            if (!schema.isObject()) {
                throw new ServiceException("排序题 optionsSchema 格式非法");
            }
            boolean allowPartial = schema.has("allowPartial") && !schema.get("allowPartial").isNull()
                && schema.get("allowPartial").asBoolean(false);
            // allowPartial=false 时忽略 minRanked（§5.1.3）；仅 allowPartial=true 时校验 1 ≤ minRanked ≤ 选项数
            if (allowPartial && schema.has("minRanked") && !schema.get("minRanked").isNull()) {
                if (!schema.get("minRanked").isNumber()) {
                    throw new ServiceException("排序题 minRanked 非法");
                }
                int minRanked = schema.get("minRanked").asInt();
                if (minRanked < 1 || minRanked > dto.getOptions().size()) {
                    throw new ServiceException("排序题 minRanked 非法");
                }
            }
        }
        if (dto.getTextMaxLength() != null) {
            throw new ServiceException("排序题不支持 textMaxLength");
        }
        dto.setMinValue(null);
        dto.setMaxValue(null);
    }

    private static void validateFile(QuestionSaveDto dto) {
        if (dto.getOptions() != null && !dto.getOptions().isNull()) {
            throw new ServiceException("文件上传题不支持 options");
        }
        dto.setOptions(null);
        JsonNode schema = dto.getOptionsSchema();
        if (schema == null || !schema.isObject()) {
            throw new ServiceException("文件上传题必须配置 optionsSchema");
        }
        // maxCount 缺省 1（与 FileUploadHandler 保持一致），范围 [1, 10]
        int maxCount = 1;
        if (schema.has("maxCount") && !schema.get("maxCount").isNull()) {
            if (!schema.get("maxCount").isNumber()) {
                throw new ServiceException("文件上传题数量限制非法");
            }
            maxCount = schema.get("maxCount").asInt();
        }
        if (maxCount < 1 || maxCount > 10) {
            throw new ServiceException("文件上传题 maxCount 须在1~10之间");
        }
        // minCount 缺省 0（与 FileUploadHandler 保持一致），范围 [0, maxCount]
        int minCount = 0;
        if (schema.has("minCount") && !schema.get("minCount").isNull()) {
            if (!schema.get("minCount").isNumber()) {
                throw new ServiceException("文件上传题数量限制非法");
            }
            minCount = schema.get("minCount").asInt();
        }
        if (minCount < 0 || minCount > maxCount) {
            throw new ServiceException("文件上传题数量限制非法");
        }
        // maxSizeMB 缺省 20，范围 [1, 100]
        if (schema.has("maxSizeMB") && !schema.get("maxSizeMB").isNull()) {
            if (!schema.get("maxSizeMB").isNumber()) {
                throw new ServiceException("文件上传题大小限制非法");
            }
            BigDecimal maxSize = schema.get("maxSizeMB").decimalValue();
            if (maxSize.compareTo(BigDecimal.ONE) < 0 || maxSize.compareTo(new BigDecimal("100")) > 0) {
                throw new ServiceException("文件上传题 maxSizeMB 须在1~100之间");
            }
        }
        // accept 必填且每项须在系统扩展名白名单内（允许带前导点、大小写不敏感）
        JsonNode accept = schema.get("accept");
        if (accept == null || !accept.isArray() || accept.isEmpty()) {
            throw new ServiceException("文件上传题必须配置 accept 扩展名");
        }
        for (JsonNode item : accept) {
            String ext = item == null || item.isNull() ? "" : item.asText("").trim().toLowerCase(Locale.ROOT);
            if (ext.startsWith(".")) {
                ext = ext.substring(1);
            }
            if (ext.isEmpty() || !FILE_ALLOWED_EXT.contains(ext)) {
                throw new ServiceException("文件上传题扩展名不在白名单内: " + ext);
            }
        }
        if (dto.getTextMaxLength() != null) {
            throw new ServiceException("文件上传题不支持 textMaxLength");
        }
        dto.setMinValue(null);
        dto.setMaxValue(null);
    }

    private static void requireOptions(QuestionSaveDto dto, int minSize) {
        JsonNode options = dto.getOptions();
        if (options == null || !options.isArray() || options.size() < minSize) {
            throw new ServiceException("选项不能为空且至少需要" + minSize + "项");
        }
        Set<String> keys = new HashSet<>();
        for (JsonNode opt : options) {
            if (opt == null || !opt.isObject()) {
                throw new ServiceException("选项格式非法");
            }
            String key = text(opt, "key");
            if (StringUtils.isBlank(key)) {
                throw new ServiceException("选项key不能为空");
            }
            key = key.trim();
            if (!key.matches(OPTION_KEY_REGEX)) {
                throw new ServiceException("选项key非法: " + key);
            }
            if (!keys.add(key)) {
                throw new ServiceException("选项key重复: " + key);
            }
            if (StringUtils.isBlank(text(opt, "label"))) {
                throw new ServiceException("选项文案不能为空");
            }
        }
    }

    private static void validateKeyedArray(JsonNode array, String label, boolean needLabel) {
        if (array == null || !array.isArray() || array.isEmpty()) {
            throw new ServiceException(label + "不能为空");
        }
        if (array.size() > MAX_OPTION_SIZE) {
            throw new ServiceException(label + "数量不能超过" + MAX_OPTION_SIZE);
        }
        Set<String> keys = new HashSet<>();
        for (JsonNode item : array) {
            if (item == null || !item.isObject()) {
                throw new ServiceException(label + "格式非法");
            }
            String key = text(item, "key");
            if (StringUtils.isBlank(key) || !key.matches(MATRIX_KEY_REGEX)) {
                throw new ServiceException(label + "key非法: " + key);
            }
            if (!keys.add(key)) {
                throw new ServiceException(label + "key不能重复: " + key);
            }
            if (needLabel && StringUtils.isBlank(text(item, "label"))) {
                throw new ServiceException(label + "文案不能为空");
            }
            if (item.has("score") && !item.get("score").isNull() && !item.get("score").isNumber()) {
                throw new ServiceException(label + "分值非法");
            }
        }
    }

    private static BigDecimal decimalField(JsonNode node, String field, String message) {
        if (!node.has(field) || node.get(field).isNull() || !node.get(field).isNumber()) {
            throw new ServiceException(message);
        }
        return node.get(field).decimalValue();
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asText();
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
