package org.dromara.survey.survey.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 新建问卷/版本结果 VO
 */
@Data
public class SurveyCreateResultVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 问卷ID
     */
    private Long surveyId;

    /**
     * 新建版本ID
     */
    private Long versionId;

    /**
     * 新建版本号 / 创建失败时的当前未审批通过版本号
     */
    private Integer versionNo;

    /**
     * 是否创建成功
     */
    private Boolean success;

    /**
     * 失败原因
     */
    private String message;

    /**
     * 当前题目数（模板快照题 + 批量初始题）
     */
    private Integer questionCount;

    /**
     * 引用模板时记录来源模板ID
     */
    private Long sourceTemplateId;

    /**
     * 引用模板时记录来源模板版本号
     */
    private Integer sourceTemplateVersionNo;

    /**
     * 发布（提交审批）结果；仅 publish=true 时返回
     */
    private ApprovalSubmitResultVo approval;

}
