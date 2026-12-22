package org.dromara.survey.support.domain;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 业务表实体基类
 *
 * <p>
 * 业务表（{@code survey_*} / {@code question*}）不含 {@code create_dept} 与 {@code tenant_id}，
 * 审计列名为 {@code creator / create_time / updater / update_time}，与系统模块 {@code BaseEntity}
 * （{@code create_by / create_dept ...}）列名不同，故不能继承 {@code BaseEntity}，否则 MyBatis-Plus 会拼出不存在的列。
 * 按《问卷题目架构设计》附录 A.2：沿用本仓库独立实体，审计字段在写入时手动赋值（读写分层的查询接口不涉及）。
 * </p>
 */
@Data
public class SurveyBaseEntity implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 创建人ID
     */
    private Long creator;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 更新人ID
     */
    private Long updater;

    /**
     * 更新时间
     */
    private Date updateTime;
}
