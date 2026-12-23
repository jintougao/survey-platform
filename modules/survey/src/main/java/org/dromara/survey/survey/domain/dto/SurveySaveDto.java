package org.dromara.survey.survey.domain.dto;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 新建/修改问卷 Service 入参 DTO
 */
@Data
public class SurveySaveDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 问卷ID（修改时必填）
     */
    private Long id;

    private String title;
    private String coverImage;
    private Long deptId;
    private String deptName;
    private Integer approvalRequired;
    private JsonNode approvalFlow;
    private Integer sortOrder;
    private String remarks;
    private Integer surveyType;
    private Integer belongScope;

    // ---------- 仅新建问卷时 V1 草稿默认设置 ----------

    private String versionName;
    private String description;
    private Integer anonymous;
    private Integer oneResponse;
    private Integer limitScope;
    private Integer answerMode;
    private Integer bizKeyType;
    private Integer defaultLang;
    private List<Integer> supportLangs;
    private Date startTime;
    private Date endTime;

    // ---------- 仅新建问卷时生效：选择模板 / 批量初始题目 ----------

    /** 选择模板创建时传：模板版本ID（启用模板的启用版本） */
    private Long templateVersionId;

    /** 批量新增初始题目（结构与单题保存一致） */
    private List<QuestionSaveDto> questions;
}
