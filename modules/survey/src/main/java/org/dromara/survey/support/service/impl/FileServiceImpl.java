package org.dromara.survey.support.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.ServletUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.survey.engine.question.QuestionSchemaParser;
import org.dromara.survey.support.service.IFileService;
import org.dromara.survey.support.domain.dto.SurveyFileDto;
import org.dromara.survey.support.domain.SurveyFile;
import org.dromara.survey.support.mapper.SurveyFileMapper;
import org.dromara.survey.survey.domain.Question;
import org.dromara.survey.survey.domain.SurveyVersion;
import org.dromara.survey.survey.domain.SurveyVersionQuestion;
import org.dromara.survey.survey.mapper.QuestionMapper;
import org.dromara.survey.survey.mapper.SurveyVersionMapper;
import org.dromara.survey.survey.mapper.SurveyVersionQuestionMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * 附件服务实现（本地私有目录存储；生产可替换为 OSS/MINIO 适配实现）
 */
@Service
@RequiredArgsConstructor
public class FileServiceImpl implements IFileService {

    private static final String ANON_SALT = "survey-anon-salt";
    private static final Set<String> DEFAULT_ACCEPT = Set.of(
        "jpg", "jpeg", "png", "gif", "pdf", "doc", "docx", "xls", "xlsx");

    private final SurveyFileMapper fileMapper;
    private final SurveyVersionQuestionMapper relationMapper;
    private final QuestionMapper questionMapper;
    private final SurveyVersionMapper versionMapper;
    private final QuestionSchemaParser schemaParser;

    @Value("${survey.file.local-dir:./data/survey-files}")
    private String localDir = "./data/survey-files";
    @Value("${survey.file.max-size-mb:20}")
    private int globalMaxSizeMb = 20;

    /**
     * 上传文件（文件上传题：questionId 为版本题目关系ID）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public SurveyFileDto upload(Long questionId, MultipartFile file, String clientIp) {
        if (file == null || file.isEmpty()) {
            throw new ServiceException("请选择要上传的文件");
        }
        // 校验版本题目关系存在且处于启用状态
        SurveyVersionQuestion relation = relationMapper.selectById(questionId);
        if (relation == null || !Integer.valueOf(0).equals(relation.getEnable())) {
            throw new ServiceException("题目不存在或已停用");
        }
        // 仅文件上传题（题型10）允许上传
        Question question = questionMapper.selectById(relation.getQuestionId());
        if (question == null || !Integer.valueOf(10).equals(question.getQuestionType())) {
            throw new ServiceException("当前题目不支持文件上传");
        }
        // 解析题型 schema 的文件大小限制，配置非法时回退全局配置
        JsonNode schema = schemaParser.parse(question.getOptionsSchema());
        int maxSizeMb = schema.path("maxSizeMB").asInt(globalMaxSizeMb);
        if (maxSizeMb <= 0 || maxSizeMb > 100) {
            maxSizeMb = globalMaxSizeMb;
        }
        // 校验文件大小上限
        long maxBytes = (long) maxSizeMb * 1024 * 1024;
        if (file.getSize() > maxBytes) {
            throw new ServiceException("文件大小超出限制（最大" + maxSizeMb + "MB）");
        }
        // 清洗文件名并校验扩展名白名单
        String fileName = sanitizeFileName(file.getOriginalFilename());
        String ext = extOf(fileName);
        Set<String> accept = acceptOf(schema);
        if (!accept.contains(ext)) {
            throw new ServiceException("不支持的文件类型: " + ext);
        }
        // 归属问卷版本必须存在
        SurveyVersion version = versionMapper.selectById(relation.getVersionId());
        if (version == null) {
            throw new ServiceException("版本不存在");
        }
        Date now = new Date();
        // 按 问卷/日期 分目录生成随机对象键并写入本地磁盘
        String datePath = new SimpleDateFormat("yyyy/MM/dd").format(now);
        String objectKey = "survey/" + version.getSurveyId() + "/" + datePath + "/" + UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path target = Paths.get(localDir, objectKey);
        try {
            Files.createDirectories(target.getParent());
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new ServiceException("文件保存失败");
        }
        // 组装附件元数据（摘要、上传者标识等）
        SurveyFile entity = new SurveyFile();
        entity.setSurveyId(version.getSurveyId());
        entity.setVersionId(version.getId());
        entity.setQuestionId(questionId);
        entity.setFileName(fileName);
        entity.setFileSize(file.getSize());
        entity.setExt(ext);
        entity.setMimeType(file.getContentType());
        entity.setObjectKey(objectKey);
        try {
            entity.setSha256(sha256Hex(target));
        } catch (Exception ignored) {
            entity.setSha256(null);
        }
        // 登录用户记录 userId；匿名上传记录 盐+问卷+IP 哈希指纹用于后续下载鉴权
        Long userId = LoginHelper.getUserId();
        if (userId != null) {
            entity.setUploaderId(userId);
        } else {
            entity.setUploaderAnonKey(sha256Hex(ANON_SALT + ":" + version.getSurveyId() + ":" + (clientIp == null ? "" : clientIp)));
        }
        // 初始为临时未绑定状态（0），绑定答卷后置为1
        entity.setStatus(0);
        entity.setBizType(1);
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        fileMapper.insert(entity);
        return toDto(entity);
    }

    /**
     * 绑定附件到答卷/业务对象
     */
    @Override
    public void bindFiles(Long answerId, Collection<Long> fileIds) {
        if (fileIds == null || fileIds.isEmpty()) {
            return;
        }
        // 逐个校验附件存在且为未绑定状态（0），绑定后状态置为1
        for (Long fileId : fileIds) {
            SurveyFile file = fileMapper.selectById(fileId);
            if (file == null || !Integer.valueOf(0).equals(file.getStatus())) {
                throw new ServiceException("附件不存在或已失效: " + fileId);
            }
            file.setAnswerId(answerId);
            file.setStatus(1);
            file.setUpdateTime(new Date());
            fileMapper.updateById(file);
        }
    }

    /**
     * 读取文件元数据
     */
    @Override
    public SurveyFileDto get(Long fileId) {
        SurveyFile file = fileMapper.selectById(fileId);
        // 已删除（状态9）视为附件不存在
        if (file == null || Integer.valueOf(9).equals(file.getStatus())) {
            throw new ServiceException("附件不存在");
        }
        return toDto(file);
    }

    /**
     * 下载（返回资源 + 元数据）
     */
    @Override
    public FileDownload download(Long fileId, String sign) {
        SurveyFile file = fileMapper.selectById(fileId);
        if (file == null || Integer.valueOf(9).equals(file.getStatus())) {
            throw new ServiceException("附件不存在");
        }
        // 下载鉴权：优先校验签名，其次上传者本人，最后核对匿名上传者 IP 指纹
        boolean ok = StringUtils.isNotBlank(sign) && sign.equals(sign(fileId));
        if (!ok) {
            Long userId = LoginHelper.getUserId();
            boolean uploader = userId != null && userId.equals(file.getUploaderId());
            if (!uploader) {
                String clientIp = ServletUtils.getClientIP();
                String anonKey = sha256Hex(ANON_SALT + ":" + file.getSurveyId() + ":"
                    + (clientIp == null ? "" : clientIp));
                boolean anonUploader = file.getUploaderAnonKey() != null
                    && file.getUploaderAnonKey().equals(anonKey);
                if (!anonUploader) {
                    throw new ServiceException("无权下载该附件");
                }
            }
        }
        // 磁盘文件缺失时拒绝下载
        File disk = new File(localDir, file.getObjectKey());
        if (!disk.exists()) {
            throw new ServiceException("附件文件缺失");
        }
        Resource resource = new FileSystemResource(disk);
        return new FileDownload(toDto(file), resource);
    }

    /**
     * 清理超过指定小时数的临时附件，返回清理数量
     */
    @Override
    public int cleanTempFiles(int expireHours) {
        // 计算超期时间阈值，筛选超期的临时附件（状态0）
        Date threshold = new Date(System.currentTimeMillis() - expireHours * 3_600_000L);
        List<SurveyFile> temps = fileMapper.selectList(Wrappers.<SurveyFile>lambdaQuery()
            .eq(SurveyFile::getStatus, 0)
            .lt(SurveyFile::getCreateTime, threshold));
        int count = 0;
        for (SurveyFile file : temps) {
            try {
                Files.deleteIfExists(Paths.get(localDir, file.getObjectKey()));
            } catch (IOException ignored) {
                // 忽略清理失败，保留记录待下次清理
                continue;
            }
            // 删除成功后置为已删除（状态9）
            file.setStatus(9);
            file.setUpdateTime(new Date());
            fileMapper.updateById(file);
            count++;
        }
        return count;
    }

    /**
     * 校验附件归属（SPI 用）
     */
    @Override
    public void validateReference(Long fileId) {
        SurveyFile file = fileMapper.selectById(fileId);
        // 已删除（状态9）视为无效附件引用
        if (file == null || Integer.valueOf(9).equals(file.getStatus())) {
            throw new ServiceException("附件不存在或已删除: " + fileId);
        }
    }

    /**
     * 生成下载签名
     */
    @Override
    public String sign(Long fileId) {
        return sha256Hex("survey-file-sign:" + fileId);
    }

    /**
     * 将文件实体转换为 DTO
     */
    private SurveyFileDto toDto(SurveyFile entity) {
        SurveyFileDto dto = new SurveyFileDto();
        dto.setId(entity.getId());
        dto.setSurveyId(entity.getSurveyId());
        dto.setVersionId(entity.getVersionId());
        dto.setQuestionId(entity.getQuestionId());
        dto.setAnswerId(entity.getAnswerId());
        dto.setFileName(entity.getFileName());
        dto.setFileSize(entity.getFileSize());
        dto.setExt(entity.getExt());
        dto.setMimeType(entity.getMimeType());
        dto.setObjectKey(entity.getObjectKey());
        dto.setSha256(entity.getSha256());
        dto.setUploaderId(entity.getUploaderId());
        dto.setUploaderAnonKey(entity.getUploaderAnonKey());
        dto.setStatus(entity.getStatus());
        dto.setCreateTime(entity.getCreateTime());
        dto.setUpdateTime(entity.getUpdateTime());
        dto.setBizType(entity.getBizType());
        dto.setBizId(entity.getBizId());
        return dto;
    }

    /**
     * 解析题型 schema 允许的扩展名集合，未配置时回退默认白名单
     */
    private Set<String> acceptOf(JsonNode schema) {
        // schema 配置了 accept 白名单则使用配置，否则回退默认白名单
        JsonNode acceptNode = schema.path("accept");
        if (acceptNode.isArray() && !acceptNode.isEmpty()) {
            Set<String> set = new java.util.HashSet<>();
            for (JsonNode n : acceptNode) {
                set.add(n.asText().toLowerCase(Locale.ROOT));
            }
            return set;
        }
        return DEFAULT_ACCEPT;
    }

    /**
     * 清洗文件名（去除路径与控制字符，防目录穿越，超长截断）
     */
    private String sanitizeFileName(String original) {
        if (StringUtils.isBlank(original)) {
            return "file";
        }
        // 去掉目录路径，仅保留文件名
        String name = original.replace("\\", "/");
        int slash = name.lastIndexOf('/');
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        name = name.replaceAll("[\\r\\n\\t\\u0000]", "").trim();
        if (name.isEmpty() || name.contains("..")) {
            name = "file";
        }
        // 超长截断并保留扩展名
        if (name.length() > 200) {
            String ext = extOf(name);
            name = name.substring(0, 180) + (ext.isEmpty() ? "" : "." + ext);
        }
        return name;
    }

    /**
     * 提取文件名扩展名（小写，无扩展名时返回 bin）
     */
    private String extOf(String name) {
        int dot = name == null ? -1 : name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) {
            return "bin";
        }
        return name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    /**
     * 计算字符串的 SHA-256 十六进制摘要
     */
    private String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 计算文件内容的 SHA-256 十六进制摘要
     */
    private String sha256Hex(Path path) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (InputStream in = Files.newInputStream(path)) {
            byte[] buf = new byte[8192];
            int len;
            while ((len = in.read(buf)) > 0) {
                digest.update(buf, 0, len);
            }
        }
        StringBuilder sb = new StringBuilder();
        for (byte b : digest.digest()) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
