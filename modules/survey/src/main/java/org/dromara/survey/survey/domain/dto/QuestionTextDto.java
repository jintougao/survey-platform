package org.dromara.survey.survey.domain.dto;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.survey.survey.domain.QuestionText;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 题目库翻译 DTO
 */
@Data
@AutoMapper(target = QuestionText.class)
public class QuestionTextDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;
    /** 题目库题目ID（question.id） */
    private Long questionId;
    /** 语言类型枚举:0简体中文 1繁体中文 2英文 3韩文 4日文（SurveyLangEnum） */
    private Integer lang;
    /** 翻译字段:question_title题目标题/question_text题干/fill_hint填写提示/label选项文案/schema_label题型契约内文案 */
    private String field;
    /** 字段定位键:field=label时为选项key;field=schema_label时为options_schema内文案键(评分labels键/子题subKey/矩阵rowKey或colKey);其余字段为空串 */
    private String optionKey;
    /** 翻译文本（富文本HTML照常XSS白名单过滤） */
    private String text;
    /** 翻译状态:0待翻译 1机器初稿 2人工确认(默认2;仅2且text非空有效) */
    private Integer translateStatus;
    /** 创建人ID */
    private Long creator;
    /** 创建时间 */
    private Date createTime;
    /** 更新人ID */
    private Long updater;
    /** 更新时间 */
    private Date updateTime;
}
