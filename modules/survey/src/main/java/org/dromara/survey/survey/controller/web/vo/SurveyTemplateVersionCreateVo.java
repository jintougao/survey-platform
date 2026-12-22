package org.dromara.survey.survey.controller.web.vo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.survey.survey.service.dto.SurveyTemplateVersionCreateDto;

import java.io.Serial;
import java.io.Serializable;

/**
 * 模板另存为新版本入参 VO
 */
@Data
@AutoMapper(target = SurveyTemplateVersionCreateDto.class, reverseConvertGenerate = false)
public class SurveyTemplateVersionCreateVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 来源模板版本ID（为空时取当前启用版本，否则取最新版本）
     */
    private Long sourceVersionId;

    @Size(max = 100, message = "版本备注名长度不能超过{max}个字符")
    private String versionName;

    @Size(max = 200, message = "模板标题长度不能超过{max}个字符")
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
