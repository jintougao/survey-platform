package org.dromara.survey.survey.domain.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 问卷设计保存 / 发布入参 DTO（外观设置 + 题目 + 逻辑关系 + 翻译）
 */
@Data
public class SurveyDesignSaveDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 版本外观与设置（为空表示不修改）
     */
    private SurveyVersionUpdateDto version;

    /**
     * 题目列表（为空表示不修改；id 为空新增，非空修改/排序）
     */
    private List<QuestionSaveDto> questions;

    /**
     * 逻辑规则列表（为空表示不修改；空数组表示清空全部）
     */
    private List<LogicRuleSaveDto> logicRules;

    /**
     * 版本全部翻译信息（为空表示不修改）
     */
    private List<SurveyTextDto> texts;

    /**
     * 是否发布：true=保存后提交审批；false/缺省=仅保存草稿
     */
    private Boolean publish;

    /**
     * 提交审批备注（publish=true 时可选）
     */
    private String submitNote;

}
