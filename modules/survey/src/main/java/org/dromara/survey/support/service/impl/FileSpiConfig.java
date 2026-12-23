package org.dromara.survey.support.service.impl;

import lombok.RequiredArgsConstructor;
import org.dromara.survey.engine.spi.FileReferenceValidator;
import org.dromara.survey.engine.spi.FileUrlSigner;
import org.dromara.survey.support.service.IFileService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 文件题 SPI 实现装配（附件引用校验 / 下载 URL 签名）
 */
@Configuration
@RequiredArgsConstructor
public class FileSpiConfig {

    private final IFileService fileService;

    /**
     * 注册附件引用校验 SPI，委托文件服务校验附件归属
     */
    @Bean
    public FileReferenceValidator fileReferenceValidator() {
        return fileService::validateReference;
    }

    /**
     * 注册文件下载地址签名 SPI，生成带签名的下载地址
     */
    @Bean
    public FileUrlSigner fileUrlSigner() {
        return fileId -> "/app/survey/file/" + fileId + "/download?sign=" + fileService.sign(fileId);
    }
}
