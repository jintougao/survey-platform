package org.dromara.survey.survey.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serial;
import java.io.Serializable;
import org.dromara.survey.survey.domain.dto.SurveyTemplateVersionDto;

/**
 * SurveyTemplateVersion VO（出参 / 入参）
 */
@Data
@AutoMapper(target = SurveyTemplateVersionDto.class)
public class SurveyTemplateVersionVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 主键ID
     */
    private Long id;
    /**
     * 模板ID
     */
    private Long templateId;
    /**
     * 版本号（递增）
     */
    private Integer versionNo;
    /**
     * 版本备注名
     */
    private String versionName;
    /**
     * 模板标题快照
     */
    private String title;
    /**
     * 默认匿名设置：1匿名 0实名（选用模板时作为问卷默认值）
     */
    private Integer anonymous;
    /**
     * 默认一人一次设置：1是 0否
     */
    private Integer oneResponse;
    /**
     * 默认限制范围：1整问卷 2按版本 3按就诊批次 4按调查批次
     */
    private Integer limitScope;
    /**
     * 1单次提交 2可覆盖(默认作答设置)
     */
    private Integer answerMode;
    /**
     * 0无 1门诊号 2住院号 3工号 4自定义
     */
    private Integer bizKeyType;
    /**
     * 布局JSON（画布，前端资产，后端透明存储）
     */
    private String layoutJson;
    /**
     * 0草稿 1启用 2停用(含被替代) 9删除
     */
    private Integer status;
}
