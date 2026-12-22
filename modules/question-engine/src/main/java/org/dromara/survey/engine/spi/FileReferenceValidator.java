package org.dromara.survey.engine.spi;

/**
 * SPI钩子 文件题附件引用校验回调（由 survey 侧实现：附件存在性 / 归属校验）
 * <p>
 *     在 FileSpiConfig.java 装配
 *     见《问卷题目架构设计》§5.9 / §5.1.1。
 * </p>
 */
@FunctionalInterface
public interface FileReferenceValidator {

    /**
     * 校验附件存在且归属当前作答主体，不通过时抛出业务异常
     *
     * @param fileId 附件ID（survey_file.id）
     */
    void validate(Long fileId);
}
