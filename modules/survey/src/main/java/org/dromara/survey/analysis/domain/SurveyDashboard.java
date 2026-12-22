package org.dromara.survey.analysis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.survey.support.domain.SurveyBaseEntity;
import java.util.Date;

/**
 * survey_dashboard 实体（由 DDL 生成）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("survey_dashboard")
public class SurveyDashboard extends SurveyBaseEntity {

    /** 主键ID */
    @TableId("id")
    private Long id;
    /** 看板名称 */
    @TableField("board_name")
    private String boardName;
    /** 0 禁用 1 启用 9 删除（新建默认禁用） */
    private Integer status;
    /** 可见角色（JSON）：dept_contact/dept_leader/hospital_admin/external */
    @TableField("visible_roles")
    private String visibleRoles;
    /** 0 未开启 1 免登录链接 2 口令访问 */
    @TableField("share_mode")
    private Integer shareMode;
    /** 访问口令哈希（share_mode=2） */
    @TableField("share_password_hash")
    private String sharePasswordHash;
    /** 分享令牌（重新生成即替换） */
    @TableField("share_token")
    private String shareToken;
    /** 链接有效期（7/30/90 天） */
    @TableField("share_expire_time")
    private Date shareExpireTime;
    /** 1 只读完整看板 2 仅汇总指标卡 */
    @TableField("share_scope")
    private Integer shareScope;
    /** 是否允许外部人员访问 */
    @TableField("external_enabled")
    private Integer externalEnabled;
}
