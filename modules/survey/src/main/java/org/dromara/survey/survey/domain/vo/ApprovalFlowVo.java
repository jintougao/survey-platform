package org.dromara.survey.survey.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 审批流程设置 VO（同时作为分页查询入参）
 */
@Data
public class ApprovalFlowVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 审批流程配置ID
     */
    private Long id;
    /**
     * 适用科室id（为空=全院默认）
     */
    private Long deptId;
    /**
     * 适用科室名称
     */
    private String deptName;
    /**
     * 1 角色（默认 dept_leader） 2 指定用户
     */
    private Integer level1ApproverType;
    /**
     * 角色 key 或用户 id 列表（JSON）
     */
    private String level1ApproverValue;
    /**
     * 二级审批人类型：1角色 2指定用户
     */
    private Integer level2ApproverType;
    /**
     * 二级审批人取值（角色 key 或用户ID列表 JSON）
     */
    private String level2ApproverValue;
    /**
     * 审批时限（小时）
     */
    private Integer timeoutHours;
    /**
     * 超时提醒：1 开启 0 关闭
     */
    private Integer remindFlag;
    /**
     * 0 启用 1 停用 9 删除
     */
    private Integer status;
    /**
     * 创建时间
     */
    private Date createTime;
    /**
     * 更新时间
     */
    private Date updateTime;
}
