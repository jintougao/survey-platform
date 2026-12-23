package org.dromara.survey.survey.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 缺失译文明细
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MissingTranslationDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 题目ID */
    private Long questionId;
    /** 题号 */
    private Integer questionNo;
    /** 题目标题 */
    private String questionTitle;
    /** 缺失译文字段 */
    private String field;
    /** 选项键（label/schema_label 字段时有值） */
    private String optionKey;
    /** 缺失语言编码 */
    private Integer lang;
}
