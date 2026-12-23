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

    /** 问卷标题 */
    private String title;
    /** 封面图URL */
    private String coverImage;
    /** 归属机构ID */
    private Long deptId;
    /** 归属机构名称 */
    private String deptName;
    /** 必须审批：1是 0否 */
    private Integer approvalRequired;
    /** 审批流JSON */
    private JsonNode approvalFlow;
    /** 排序号 */
    private Integer sortOrder;
    /** 备注 */
    private String remarks;
    /** 问卷类型：1门诊 2住院 3职工 4职能部门 5医技部门 6其他 */
    private Integer surveyType;
    /** 可见范围：1全院通用 2科室自建 */
    private Integer belongScope;

    // ---------- 仅新建问卷时 V1 草稿默认设置 ----------

    private String versionName;
    /** 问卷说明（富文本） */
    private String description;
    /** 匿名作答：1匿名 0实名 */
    private Integer anonymous;
    /** 一人一次：1是 0否 */
    private Integer oneResponse;
    /** 限制范围：1整问卷 2按版本 3按就诊批次 4按调查批次 */
    private Integer limitScope;
    /** 答卷模式：1单次提交 2可覆盖 */
    private Integer answerMode;
    /** 业务标识类型：0无 1门诊号 2住院号 3工号 4自定义 */
    private Integer bizKeyType;
    /** 默认语言枚举码：0简体中文 1繁体中文 2英文 3韩文 4日文 */
    private Integer defaultLang;
    /** 支持语言枚举码集合 */
    private List<Integer> supportLangs;
    /** 采集窗口开始时间 */
    private Date startTime;
    /** 采集窗口结束时间 */
    private Date endTime;

    // ---------- 仅新建问卷时生效：选择模板 / 批量初始题目 ----------

    /** 选择模板创建时传：模板版本ID（启用模板的启用版本） */
    private Long templateVersionId;

    /** 批量新增初始题目（结构与单题保存一致） */
    private List<QuestionSaveDto> questions;
}
