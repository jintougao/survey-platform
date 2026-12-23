package org.dromara.survey.survey.domain.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 模板标签维护入参 VO（写入系统字典 survey_template_tag）
 */
@Data
public class SurveyTemplateTagVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 标签名称（字典标签）
     */
    @NotBlank(message = "标签名称不能为空")
    @Size(max = 100, message = "标签名称长度不能超过{max}个字符")
    private String dictLabel;

    /**
     * 标签键值（字典键值；不传时默认取标签名称）
     */
    @Size(max = 100, message = "标签键值长度不能超过{max}个字符")
    private String dictValue;

    /**
     * 排序号（升序）
     */
    private Integer dictSort;

    /**
     * 备注
     */
    @Size(max = 500, message = "备注长度不能超过{max}个字符")
    private String remark;
}
