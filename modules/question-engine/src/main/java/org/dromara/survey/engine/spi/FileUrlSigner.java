package org.dromara.survey.engine.spi;

/**
 * 文件下载 URL 签名回调（由 survey 侧实现：私有桶签名 / 代理下载）
 * <p>供 {@code RenderContext.fileUrlSigner} 使用，见《问卷题目架构设计》§5.9。</p>
 */
@FunctionalInterface
public interface FileUrlSigner {

    /**
     * 生成文件下载 URL
     *
     * @param fileId 附件ID（survey_file.id）
     * @return 下载 URL
     */
    String sign(Long fileId);
}
