package org.dromara.survey.survey.domain.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 引用模板创建问卷 DTO
 */
@Data
public class FromTemplateDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /** 模板版本ID */
    private Long templateVersionId;
    /** 问卷标题（为空时取模板版本标题） */
    private String title;
    /** 归属机构ID */
    private Long deptId;
    /** 归属机构名称 */
    private String deptName;
    /** 问卷类型：1门诊 2住院 3职工 4职能部门 5医技部门 6其他 */
    private Integer surveyType;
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
}
