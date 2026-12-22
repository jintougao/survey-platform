package org.dromara.survey.support.service;

import org.dromara.survey.support.service.dto.SurveyFileDto;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.util.Collection;
import java.util.List;

/**
 * 附件服务（文件上传题 / 工单附件 / 表扬附件通用）
 */
public interface IFileService {

    /**
     * 上传文件（文件上传题：questionId 为版本题目关系ID）
     */
    SurveyFileDto upload(Long questionId, MultipartFile file, String clientIp);

    /**
     * 绑定附件到答卷/业务对象
     */
    void bindFiles(Long answerId, Collection<Long> fileIds);

    /**
     * 读取文件元数据
     */
    SurveyFileDto get(Long fileId);

    /**
     * 下载（返回资源 + 元数据）
     */
    FileDownload download(Long fileId, String sign);

    /**
     * 清理超过指定小时数的临时附件，返回清理数量
     */
    int cleanTempFiles(int expireHours);

    /**
     * 校验附件归属（SPI 用）
     */
    void validateReference(Long fileId);

    /**
     * 生成下载签名
     */
    String sign(Long fileId);

    record FileDownload(SurveyFileDto meta, Resource resource) {
    }
}
