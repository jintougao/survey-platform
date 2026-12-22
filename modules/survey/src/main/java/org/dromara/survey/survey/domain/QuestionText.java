package org.dromara.survey.survey.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;

/**
 * 题目库多语言翻译表 question_text
 * <p>译文跟题目走，被所有引用该题的问卷与模板共享；新建题目行（写时复制）时整行复制。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("question_text")
public class QuestionText extends SurveyBaseEntity {

    /**
     * 主键ID
     */
    @TableId("id")
    private Long id;

    /**
     * 题目库题目ID（question.id）
     */
    private Long questionId;

    /**
     * 语言类型枚举：0简体中文 1繁体中文 2英文 3韩文 4日文
     */
    private Integer lang;

    /**
     * 翻译字段：question_title / question_text / fill_hint / label / schema_label
     */
    private String field;

    /**
     * 字段定位键（label=选项key；schema_label=schema文案键；其余为空串）
     */
    private String optionKey;

    /**
     * 翻译文本
     */
    private String text;

    /**
     * 翻译状态：0待翻译 1机器初稿 2人工确认
     */
    private Integer translateStatus;
}
