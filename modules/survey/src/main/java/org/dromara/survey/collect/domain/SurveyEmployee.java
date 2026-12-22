package org.dromara.survey.collect.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;
import java.util.Date;

/**
 * survey_employee 实体（由 DDL 生成）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_employee")
public class SurveyEmployee extends SurveyBaseEntity {

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 工号（唯一） */
    @TableField("emp_no")
    private String empNo;
    /** 姓名 */
    private String name;
    /** 科室 id */
    @TableField("dept_id")
    private Long deptId;
    /** 科室名称 */
    @TableField("dept_name")
    private String deptName;
    /** 岗位 */
    @TableField("post_name")
    private String postName;
    /** 职称：正高/副高/中级/初级 */
    private String title;
    /** 手机号（脱敏） */
    private String phone;
    /** 0 在职 1 调岗 2 离职（调岗/离职不纳入当期投放） */
    private Integer status;
    /** 答卷数（统计） */
    @TableField("answer_count")
    private Integer answerCount;
    /** 同步/导入时间 */
    @TableField("sync_time")
    private Date syncTime;
}
