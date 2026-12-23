package org.dromara.survey.survey.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;

/**
 * 审批流程设置（按科室，两级审批）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_approval_flow")
public class SurveyApprovalFlow extends SurveyBaseEntity {

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 适用科室id（为空=全院默认） */
    private Long deptId;
    /** 适用科室名称 */
    private String deptName;
    /** 1 角色（默认 dept_leader） 2 指定用户 */
    private Integer level1ApproverType;
    /** 角色 key 或用户 id 列表（JSON） */
    private String level1ApproverValue;
    /** 1 角色（默认 hospital_admin） 2 指定用户 */
    private Integer level2ApproverType;
    /** 同上 */
    private String level2ApproverValue;
    /** 审批时限（小时） */
    private Integer timeoutHours;
    /** 超时提醒：1 开启 0 关闭 */
    private Integer remindFlag;
    /** 0 启用 1 停用 9 删除 */
    private Integer status;
}
