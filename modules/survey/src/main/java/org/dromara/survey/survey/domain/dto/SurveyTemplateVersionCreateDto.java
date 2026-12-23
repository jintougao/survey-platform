package org.dromara.survey.survey.domain.dto;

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

    /** 默认匿名设置：1匿名 0实名（选用模板时作为问卷默认值） */
    private Integer anonymous;
    /** 默认一人一次设置：1是 0否 */
    private Integer oneResponse;
    /** 默认限制范围：1整问卷 2按版本 3按就诊批次 4按调查批次 */
    private Integer limitScope;
    /** 1单次提交 2可覆盖(默认作答设置) */
    private Integer answerMode;
    /** 0无 1门诊号 2住院号 3工号 4自定义 */
    private Integer bizKeyType;
    /** 布局JSON（画布，前端资产，后端透明存储） */
    private String layoutJson;

    /**
     * 是否保存后立即切换启用指针（启用态保存即生效）
     */
    private Boolean switchActive;
}
