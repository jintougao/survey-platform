package org.dromara.survey.engine.question.handler;

import com.fasterxml.jackson.databind.JsonNode;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.survey.engine.question.AnswerKind;
import org.dromara.survey.engine.question.AnswerRenderVo;
import org.dromara.survey.engine.question.AnswerValue;
import org.dromara.survey.engine.question.EngineJson;
import org.dromara.survey.engine.question.QuestionHandler;
import org.dromara.survey.engine.question.QuestionMeta;
import org.dromara.survey.engine.question.QuestionPayload;
import org.dromara.survey.engine.question.QuestionSchemaParser;
import org.dromara.survey.engine.question.QuestionStatVo;
import org.dromara.survey.engine.question.QuestionSupport;
import org.dromara.survey.engine.question.RenderContext;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 题型 10：文件上传题
 * <p>答案 JSON：[{"fileId":"...","fileName":"体检报告.pdf","size":123456}]；见 §5.1.3 / §5.9。</p>
 */
@Component
public class FileUploadHandler implements QuestionHandler {

    /**
     * 系统扩展名白名单默认值（可由 survey.file.allowed-ext 配置；handler 仅做结构校验）
     */
    private static final Set<String> DEFAULT_ALLOWED_EXT = Set.of(
        "jpg", "jpeg", "png", "gif", "pdf", "doc", "docx", "xls", "xlsx");

    private final QuestionSchemaParser parser;

    private record FileSchema(int minCount, int maxCount, int maxSizeMB, Set<String> accept) {
    }

    /**
     * 构造文件上传题处理器
     */
    public FileUploadHandler(QuestionSchemaParser parser) {
        this.parser = parser;
    }

    /**
     * 题型枚举值
     */
    @Override
    public int type() {
        return 10;
    }

    /**
     * 题型元信息
     */
    @Override
    public QuestionMeta meta() {
        return new QuestionMeta(10, "FILE", "文件上传", AnswerKind.FILE, true);
    }

    /**
     * 保存题目时的定义校验
     */
    @Override
    public void validateDefinition(QuestionPayload payload) {
        if (!QuestionSupport.isBlank(payload.options())) {
            throw new ServiceException("文件上传题不支持 options");
        }
        if (payload.textMaxLength() != null) {
            throw new ServiceException("文件上传题不支持 textMaxLength");
        }
        FileSchema schema = schema(payload);
        if (payload.required() && schema.minCount() < 1) {
            throw new ServiceException("必答文件题最小上传数须大于等于1");
        }
    }

    /**
     * 提交答卷时的答案校验
     */
    @Override
    public void validateAnswer(QuestionPayload payload, AnswerValue answer) {
        FileSchema schema = schema(payload);
        JsonNode node = answer == null ? null : EngineJson.parse(answer.json());
        boolean empty = node == null || !node.isArray() || node.isEmpty();
        if (empty) {
            QuestionSupport.requireAnswered(payload, false, "请上传文件");
            return;
        }
        int minCount = payload.required() ? Math.max(schema.minCount(), 1) : schema.minCount();
        if (node.size() < minCount) {
            throw new ServiceException("至少上传" + minCount + "个文件");
        }
        if (node.size() > schema.maxCount()) {
            throw new ServiceException("最多上传" + schema.maxCount() + "个文件");
        }
        Set<String> fileIds = new LinkedHashSet<>();
        for (JsonNode item : node) {
            if (!item.isObject()) {
                throw new ServiceException("文件答案格式非法");
            }
            JsonNode fileIdNode = item.get("fileId");
            if (fileIdNode == null || fileIdNode.isNull() || fileIdNode.asText().isBlank()) {
                throw new ServiceException("文件ID不能为空");
            }
            String fileId = fileIdNode.asText();
            if (!fileIds.add(fileId)) {
                throw new ServiceException("文件重复: " + fileId);
            }
            String fileName = EngineJson.text(item, "fileName");
            if (fileName != null && !fileName.isBlank()) {
                if (fileName.contains("/") || fileName.contains("\\") || fileName.contains("..")) {
                    throw new ServiceException("文件名非法");
                }
                int dot = fileName.lastIndexOf('.');
                String ext = dot < 0 ? "" : fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
                if (!schema.accept().contains(ext)) {
                    throw new ServiceException("不支持的文件类型: " + ext);
                }
            }
            if (item.has("size") && !item.get("size").isNull()) {
                if (!item.get("size").isNumber()) {
                    throw new ServiceException("文件大小非法");
                }
                long size = item.get("size").asLong();
                if (size <= 0 || size > (long) schema.maxSizeMB() * 1024 * 1024) {
                    throw new ServiceException("文件大小超出限制");
                }
            }
        }
    }

    /**
     * 统计
     */
    @Override
    public QuestionStatVo stat(QuestionPayload payload, List<AnswerValue> answers) {
        long answered = 0;
        long totalFiles = 0;
        if (answers != null) {
            for (AnswerValue answer : answers) {
                JsonNode node = answer == null ? null : EngineJson.parse(answer.json());
                if (node == null || !node.isArray() || node.isEmpty()) {
                    continue;
                }
                answered++;
                totalFiles += node.size();
            }
        }
        QuestionStatVo vo = new QuestionStatVo();
        vo.setQuestionType(10);
        vo.setAnsweredCount(answered);
        QuestionStatVo.FileStat fileStat = new QuestionStatVo.FileStat();
        fileStat.setAnsweredCount(answered);
        fileStat.setTotalFiles(totalFiles);
        vo.setFileStats(fileStat);
        return vo;
    }

    /**
     * 回显
     */
    @Override
    public AnswerRenderVo render(QuestionPayload payload, AnswerValue answer, RenderContext ctx) {
        AnswerRenderVo vo = new AnswerRenderVo();
        List<AnswerRenderVo.FileItem> files = new ArrayList<>();
        JsonNode node = answer == null ? null : EngineJson.parse(answer.json());
        if (node != null && node.isArray()) {
            for (JsonNode item : node) {
                String fileIdText = EngineJson.text(item, "fileId");
                if (fileIdText == null) {
                    continue;
                }
                Long fileId;
                try {
                    fileId = Long.valueOf(fileIdText);
                } catch (NumberFormatException e) {
                    continue;
                }
                AnswerRenderVo.FileItem file = new AnswerRenderVo.FileItem();
                file.setFileId(fileId);
                file.setFileName(EngineJson.text(item, "fileName"));
                if (item.has("size") && item.get("size").isNumber()) {
                    file.setSize(item.get("size").asLong());
                }
                if (ctx != null && ctx.fileUrlSigner() != null) {
                    file.setUrl(ctx.fileUrlSigner().apply(fileId));
                }
                files.add(file);
            }
        }
        vo.setFiles(files);
        List<String> names = new ArrayList<>();
        for (AnswerRenderVo.FileItem file : files) {
            names.add(file.getFileName() == null ? String.valueOf(file.getFileId()) : file.getFileName());
        }
        vo.setDisplayText(String.join("、", names));
        return vo;
    }

    /**
     * 解析并校验文件上传题 schema
     */
    private FileSchema schema(QuestionPayload payload) {
        JsonNode schema = parser.parse(payload.optionsSchema());
        if (!schema.isObject()) {
            throw new ServiceException("文件上传题必须配置 optionsSchema");
        }
        int maxCount = intField(schema, "maxCount", 1);
        if (maxCount < 1 || maxCount > 10) {
            throw new ServiceException("文件上传题 maxCount 须在1~10之间");
        }
        int minCount = intField(schema, "minCount", 0);
        if (minCount < 0 || minCount > maxCount) {
            throw new ServiceException("文件上传题 minCount 非法");
        }
        int maxSizeMB = intField(schema, "maxSizeMB", 20);
        if (maxSizeMB < 1 || maxSizeMB > 100) {
            throw new ServiceException("文件上传题 maxSizeMB 须在1~100之间");
        }
        JsonNode acceptNode = schema.get("accept");
        if (acceptNode == null || !acceptNode.isArray() || acceptNode.isEmpty()) {
            throw new ServiceException("文件上传题必须配置 accept 扩展名");
        }
        Set<String> accept = new LinkedHashSet<>();
        for (JsonNode item : acceptNode) {
            String ext = item.asText("").trim().toLowerCase(Locale.ROOT);
            if (ext.startsWith(".")) {
                ext = ext.substring(1);
            }
            if (ext.isEmpty() || !DEFAULT_ALLOWED_EXT.contains(ext)) {
                throw new ServiceException("文件上传题扩展名不在白名单内: " + ext);
            }
            accept.add(ext);
        }
        return new FileSchema(minCount, maxCount, maxSizeMB, accept);
    }

    /**
     * 读取 schema 整数字段，缺失时返回默认值
     */
    private int intField(JsonNode node, String field, int defaultValue) {
        if (node.has(field) && !node.get(field).isNull()) {
            if (!node.get(field).isNumber()) {
                throw new ServiceException("文件上传题 " + field + " 非法");
            }
            return node.get(field).asInt();
        }
        return defaultValue;
    }
}
