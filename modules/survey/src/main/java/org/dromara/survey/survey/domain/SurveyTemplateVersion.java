package org.dromara.survey.survey.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;

/**
 * survey_template_version 实体（由 DDL 生成）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_template_version")
public class SurveyTemplateVersion extends SurveyBaseEntity {

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 模板ID */
    @TableField("template_id")
    private Long templateId;
    /** 版本号（递增） */
    @TableField("version_no")
    private Integer versionNo;
    /** 版本备注名 */
    @TableField("version_name")
    private String versionName;
    /** 模板标题快照 */
    private String title;
    /** 默认匿名设置：1匿名 0实名（选用模板时作为问卷默认值） */
    private Integer anonymous;
    /** 默认一人一次设置：1是 0否 */
    @TableField("one_response")
    private Integer oneResponse;
    /** 默认限制范围：1整问卷 2按版本 3按就诊批次 4按调查批次 */
    @TableField("limit_scope")
    private Integer limitScope;
    /** 1单次提交 2可覆盖(默认作答设置) */
    @TableField("answer_mode")
    private Integer answerMode;
    /** 0无 1门诊号 2住院号 3工号 4自定义 */
    @TableField("biz_key_type")
    private Integer bizKeyType;
    /** 布局JSON（画布，前端资产，后端透明存储） */
    @TableField("layout_json")
    private String layoutJson;
    /** 0草稿 1启用 2停用(含被替代) 9删除 */
    private Integer status;
}
