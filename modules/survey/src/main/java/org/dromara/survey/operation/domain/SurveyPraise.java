package org.dromara.survey.operation.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;
import java.util.Date;

/**
 * survey_praise 实体（由 DDL 生成）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_praise")
public class SurveyPraise extends SurveyBaseEntity {

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 1 感谢信 2 锦旗 3 退红包 4 口头表扬 5 线上表扬 */
    @TableField("praise_type")
    private Integer praiseType;
    /** 1 线上归集 2 线下登记 */
    private Integer source;
    /** 送花 / 感谢语 / 问卷开放题 / 线上感谢语 / 线下登记 */
    @TableField("source_detail")
    private String sourceDetail;
    /** 表扬科室 id */
    @TableField("target_dept_id")
    private Long targetDeptId;
    /** 表扬科室名称 */
    @TableField("target_dept_name")
    private String targetDeptName;
    /** 表扬对象（人员/集体名称） */
    @TableField("target_person")
    private String targetPerson;
    /** 可关联员工档案（可空） */
    @TableField("target_person_id")
    private Long targetPersonId;
    /** 发生时间 */
    @TableField("occur_time")
    private Date occurTime;
    /** 内容摘要（患者原话/事件经过） */
    private String content;
    /** 附件 JSON */
    private String attachments;
    /** 1 由 AI 识别预填 0 手工 */
    @TableField("ai_extracted")
    private Integer aiExtracted;
}
