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

    @Bean
    public FileReferenceValidator fileReferenceValidator() {
        return fileService::validateReference;
    }

    @Bean
    public FileUrlSigner fileUrlSigner() {
        return fileId -> "/app/survey/file/" + fileId + "/download?sign=" + fileService.sign(fileId);
    }
}
