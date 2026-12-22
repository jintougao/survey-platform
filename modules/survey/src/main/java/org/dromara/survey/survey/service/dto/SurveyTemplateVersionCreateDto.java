package org.dromara.survey.survey.service.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 模板版本另存为新版本 Service 入参 DTO
 */
@Data
public class SurveyTemplateVersionCreateDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 来源模板版本ID（为空时取当前启用版本，否则取最新版本）
     */
    private Long sourceVersionId;

    /**
     * 新版本备注名
     */
    private String versionName;

    /**
     * 模板标题快照
     */
    private String title;

    private Integer anonymous;
    private Integer oneResponse;
    private Integer limitScope;
    private Integer answerMode;
    private Integer bizKeyType;
    private String layoutJson;

    /**
     * 是否保存后立即切换启用指针（启用态保存即生效）
     */
    private Boolean switchActive;
}
