package org.dromara.survey.survey.domain.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 模板版本快照 DTO（引用模板创建问卷时由模板域解析提供）
 */
@Data
public class SurveyTemplateSnapshotDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 模板ID */
    private Long templateId;
    /** 模板版本ID */
    private Long templateVersionId;
    /** 模板版本号 */
    private Integer templateVersionNo;
    /** 模板版本布局 JSON（画布，前端资产） */
    private String layoutJson;
    /** 模板版本题目列表（快照） */
    private List<SurveyTemplateVersionQuestionDto> questions;
    /** 模板版本逻辑规则列表（快照） */
    private List<SurveyTemplateLogicRuleDto> logicRules;
}
